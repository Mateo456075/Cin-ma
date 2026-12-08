package fr.turgot.dao;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import fr.turgot.dao.model.Billet;
import fr.turgot.dao.model.Client;
import fr.turgot.dao.model.ControleBillet;
import fr.turgot.dao.model.ResultatControleBillet;
import fr.turgot.dao.model.Reservation;
import fr.turgot.dao.model.Salle;
import fr.turgot.dao.model.Seance;
import fr.turgot.dao.model.Siege;
import fr.turgot.dao.model.TarifBillet;
import fr.turgot.service.TicketTokenService;
import fr.turgot.utils.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

public class BilletDAO {
    private final TicketTokenService ticketTokenService;

    public BilletDAO() {
        this(new TicketTokenService());
    }

    BilletDAO(TicketTokenService ticketTokenService) {
        this.ticketTokenService = ticketTokenService;
    }

    public void create(Billet billet) {
        createAvecJeton(billet);
    }

    public TicketTokenService.GeneratedTicket createAvecJeton(Billet billet) {
        UUID publicUuid = billet.getPublicUuid() == null
                ? UUID.randomUUID()
                : UUID.fromString(billet.getPublicUuid());
        TicketTokenService.GeneratedTicket generated = new TicketTokenService.GeneratedTicket(
                publicUuid, ticketTokenService.generateToken(publicUuid));
        billet.setPublicUuid(publicUuid.toString());
        EntityManager em = JPAUtil.getEntityManagerFactory().createEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(billet);
            em.getTransaction().commit();
            return generated;
        } finally {
            em.close();
        }
    }

    public int getPlacesReservees(int seanceId) {
        EntityManager em = JPAUtil.getEntityManagerFactory().createEntityManager();
        try {
            Long total = em.createQuery(
                "SELECT COUNT(b) FROM Billet b WHERE b.seanceId = :seanceId",
                Long.class)
                .setParameter("seanceId", seanceId)
                .getSingleResult();
            return total.intValue();
        } finally {
            em.close();
        }
    }

    public int getPlacesDisponibles(int seanceId) {
        try (EntityManager em = JPAUtil.getEntityManagerFactory().createEntityManager()) {
            Seance seance = em.find(Seance.class, seanceId);
            if (seance == null) {
                return 0;
            }

            Long count = em.createQuery(
                    "SELECT COUNT(si) FROM Siege si " +
                    "WHERE si.rangee.salle.id = :salleId " +
                    "AND si.id NOT IN (" +
                    "SELECT b.siege.id FROM Billet b WHERE b.seanceId = :seanceId)",
                    Long.class)
                .setParameter("salleId", seance.getSalleId())
                .setParameter("seanceId", seanceId)
                .getSingleResult();
            return Math.toIntExact(count);
        }
    }

    public boolean createReservation(int seanceId, int clientId, int nombrePlaces) {
        return createReservationAvecJetons(seanceId, clientId, nombrePlaces).creee();
    }

    public ReservationCreee createReservationAvecJetons(
            int seanceId, int clientId, int nombrePlaces) {
        if (nombrePlaces < 1) {
            throw new IllegalArgumentException("Le nombre de places doit être positif.");
        }

        try (EntityManager em = JPAUtil.getEntityManagerFactory().createEntityManager()) {
            em.getTransaction().begin();
            try {
                Seance seance = em.find(
                        Seance.class, seanceId, LockModeType.PESSIMISTIC_WRITE);
                Client client = em.find(Client.class, clientId);
                if (seance == null || client == null
                        || seance.getDateHeure() == null
                        || !seance.getDateHeure().isAfter(java.time.LocalDateTime.now())) {
                    em.getTransaction().rollback();
                    return ReservationCreee.echec();
                }

                List<Siege> siegesDisponibles = em.createQuery(
                        "SELECT si FROM Siege si " +
                        "WHERE si.rangee.salle.id = :salleId " +
                        "AND si.id NOT IN (" +
                        "SELECT b.siege.id FROM Billet b WHERE b.seanceId = :seanceId) " +
                        "ORDER BY si.id",
                        Siege.class)
                    .setParameter("salleId", seance.getSalleId())
                    .setParameter("seanceId", seanceId)
                    .setMaxResults(nombrePlaces)
                    .getResultList();

                if (siegesDisponibles.size() < nombrePlaces) {
                    em.getTransaction().rollback();
                    return ReservationCreee.echec();
                }

                Reservation reservation = new Reservation();
                reservation.setClient(client);
                List<BilletCree> billetsCrees = new ArrayList<>();
                for (Siege siege : siegesDisponibles) {
                    TicketTokenService.GeneratedTicket generated = ticketTokenService.generate();
                    Billet billet = new Billet();
                    billet.setSeance(seance);
                    billet.setSiege(siege);
                    billet.setReservation(reservation);
                    billet.setTarif(TarifBillet.ADULTE);
                    billet.setPublicUuid(generated.publicUuid().toString());
                    reservation.getBillets().add(billet);
                    billetsCrees.add(new BilletCree(billet.getPublicUuid(), generated.token(),
                            billet.getTarif(), billet.getPrix()));
                }
                reservation.calculerMontantTotal();
                em.persist(reservation);
                em.getTransaction().commit();
                return new ReservationCreee(true, reservation.getId(), billetsCrees);
            } catch (RuntimeException e) {
                if (em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }
                if (isDuplicateSeatConstraint(e)) {
                    return ReservationCreee.echec();
                }
                throw e;
            }
        }
    }

    public ResultatControleBillet consommerBillet(String token, int utilisateurId) {
        if (utilisateurId <= 0) {
            throw new IllegalArgumentException("L'identifiant de l'opérateur doit être positif.");
        }

        try (EntityManager em = JPAUtil.getEntityManagerFactory().createEntityManager()) {
            em.getTransaction().begin();
            try {
                boolean signatureValide = false;
                int lignesModifiees = 0;
                String statutCourant = null;
                var publicUuid = ticketTokenService.verifyAndGetPublicUuid(token);
                if (publicUuid.isPresent()) {
                    signatureValide = true;
                    UUID uuid = publicUuid.get();
                    lignesModifiees = em.createNativeQuery(
                            "UPDATE billets SET statut = 'UTILISE' "
                                    + "WHERE public_uuid = :publicUuid AND statut = 'VALIDE'")
                            .setParameter("publicUuid", uuid.toString())
                            .executeUpdate();
                    if (lignesModifiees == 0) {
                        List<?> statuts = em.createNativeQuery(
                                "SELECT statut FROM billets WHERE public_uuid = :publicUuid")
                                .setParameter("publicUuid", uuid.toString())
                                .getResultList();
                        statutCourant = statuts.isEmpty() ? null : statuts.get(0).toString();
                    }
                }

                ResultatControleBillet resultat = determinerResultat(
                        signatureValide, lignesModifiees, statutCourant);
                em.persist(new ControleBillet(LocalDateTime.now(ZoneOffset.UTC),
                        utilisateurId, resultat, TicketTokenService.auditExcerpt(token)));
                em.getTransaction().commit();
                return resultat;
            } catch (RuntimeException e) {
                if (em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }
                throw e;
            }
        }
    }

    static ResultatControleBillet determinerResultat(
            boolean signatureValide, int lignesModifiees, String statutCourant) {
        if (!signatureValide) {
            return ResultatControleBillet.SIGNATURE_INVALIDE;
        }
        if (lignesModifiees == 1) {
            return ResultatControleBillet.VALIDE;
        }
        if (lignesModifiees != 0) {
            throw new IllegalStateException("Une UUID publique correspond à plusieurs billets.");
        }
        if (statutCourant == null) {
            return ResultatControleBillet.INCONNU;
        }
        return switch (statutCourant) {
            case "UTILISE" -> ResultatControleBillet.DEJA_UTILISE;
            case "ANNULE" -> ResultatControleBillet.ANNULE;
            default -> throw new IllegalStateException(
                    "Statut de billet inattendu après échec de consommation.");
        };
    }

    public record BilletCree(String publicUuid, String jeton, TarifBillet tarif,
            BigDecimal prix) {
    }

    public record ReservationCreee(boolean creee, int reservationId, List<BilletCree> billets) {
        public ReservationCreee {
            billets = List.copyOf(billets);
        }

        private static ReservationCreee echec() {
            return new ReservationCreee(false, 0, List.of());
        }
    }

    static boolean isDuplicateSeatConstraint(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException
                    && sqlException.getErrorCode() == 1062
                    && sqlException.getMessage() != null
                    && sqlException.getMessage().contains("uq_billets_seance_siege")) {
                return true;
            }
        }
        return false;
    }

    public Salle getSalleBySeanceId(int seanceId) {
        EntityManager em = JPAUtil.getEntityManagerFactory().createEntityManager();
        try {
            return em.createQuery(
                "SELECT sa FROM Salle sa JOIN Seance s ON sa.id = s.salleId WHERE s.id = :seanceId",
                Salle.class)
                .setParameter("seanceId", seanceId)
                .getSingleResult();
        } finally {
            em.close();
        }
    }
}
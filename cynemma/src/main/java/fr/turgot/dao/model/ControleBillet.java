package fr.turgot.dao.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "controles_billets")
public class ControleBillet {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private int id;

    @Column(name = "horodatage_utc", nullable = false)
    private LocalDateTime horodatageUtc;

    @Column(name = "utilisateur_id", nullable = false)
    private int utilisateurId;

    @Enumerated(EnumType.STRING)
    @Column(name = "resultat", nullable = false, length = 24)
    private ResultatControleBillet resultat;

    @Column(name = "jeton_extrait", nullable = false, length = 80)
    private String jetonExtrait;

    public ControleBillet() {
    }

    public ControleBillet(LocalDateTime horodatageUtc, int utilisateurId,
            ResultatControleBillet resultat, String jetonExtrait) {
        this.horodatageUtc = horodatageUtc;
        this.utilisateurId = utilisateurId;
        this.resultat = resultat;
        this.jetonExtrait = jetonExtrait;
    }

    public int getId() { return id; }
    public LocalDateTime getHorodatageUtc() { return horodatageUtc; }
    public int getUtilisateurId() { return utilisateurId; }
    public ResultatControleBillet getResultat() { return resultat; }
    public String getJetonExtrait() { return jetonExtrait; }
}

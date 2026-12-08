package fr.turgot.dao;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.sql.SQLException;

import org.junit.Test;

import fr.turgot.dao.model.ResultatControleBillet;

public class BilletDAOTest {
    @Test
    public void recognizesMysqlDuplicateKeyAsSeatConflict() {
        assertTrue(BilletDAO.isDuplicateSeatConstraint(
                new SQLException(
                        "Duplicate entry for key 'uq_billets_seance_siege'", "23000", 1062)));
    }

    @Test
    public void doesNotHideOtherDatabaseFailures() {
        assertFalse(BilletDAO.isDuplicateSeatConstraint(
                new SQLException("Connection failed", "08000", 0)));
        assertFalse(BilletDAO.isDuplicateSeatConstraint(
                new SQLException("Duplicate entry for key 'uq_billets_public_uuid'", "23000", 1062)));
    }

    @Test
    public void mapsAtomicConsumptionAndStoredStatusesToControlResults() {
        assertEquals(ResultatControleBillet.VALIDE,
                BilletDAO.determinerResultat(true, 1, null));
        assertEquals(ResultatControleBillet.DEJA_UTILISE,
                BilletDAO.determinerResultat(true, 0, "UTILISE"));
        assertEquals(ResultatControleBillet.ANNULE,
                BilletDAO.determinerResultat(true, 0, "ANNULE"));
        assertEquals(ResultatControleBillet.INCONNU,
                BilletDAO.determinerResultat(true, 0, null));
        assertEquals(ResultatControleBillet.SIGNATURE_INVALIDE,
                BilletDAO.determinerResultat(false, 0, null));
    }
}

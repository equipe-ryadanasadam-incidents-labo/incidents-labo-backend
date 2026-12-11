package ca.cegep.incidents.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatutTest {

    @Test
    void suivant_respecteLOrdreDeLaMachineAEtats() {
        assertEquals(Statut.ASSIGNE, Statut.OUVERT.suivant());
        assertEquals(Statut.EN_COURS, Statut.ASSIGNE.suivant());
        assertEquals(Statut.RESOLU, Statut.EN_COURS.suivant());
        assertEquals(Statut.FERME, Statut.RESOLU.suivant());
        assertNull(Statut.FERME.suivant());
    }

    @Test
    void peutPasserA_statutSuivant_retourneVrai() {
        assertTrue(Statut.OUVERT.peutPasserA(Statut.ASSIGNE));
        assertTrue(Statut.RESOLU.peutPasserA(Statut.FERME));
    }

    @Test
    void peutPasserA_retourEnArriereOuSaut_retourneFaux() {
        assertFalse(Statut.EN_COURS.peutPasserA(Statut.OUVERT));
        assertFalse(Statut.OUVERT.peutPasserA(Statut.EN_COURS));
        assertFalse(Statut.ASSIGNE.peutPasserA(Statut.ASSIGNE));
    }

    @Test
    void peutPasserA_depuisFermeOuVersNull_retourneFaux() {
        assertFalse(Statut.FERME.peutPasserA(Statut.OUVERT));
        assertFalse(Statut.OUVERT.peutPasserA(null));
    }
}
package ca.cegep.incidents.repository;

import ca.cegep.incidents.model.ChangementStatut;
import ca.cegep.incidents.model.Statut;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HistoriqueStatutRepositoryTest {

    private final HistoriqueStatutRepository repository = new HistoriqueStatutRepository();

    @Test
    void findByIncidentId_retourneLesChangementsDansLOrdre() {
        ChangementStatut premier = new ChangementStatut(1L, null, Statut.OUVERT, LocalDateTime.now());
        ChangementStatut deuxieme = new ChangementStatut(1L, Statut.OUVERT, Statut.ASSIGNE, LocalDateTime.now());
        repository.enregistrer(premier);
        repository.enregistrer(deuxieme);
        repository.enregistrer(new ChangementStatut(2L, null, Statut.OUVERT, LocalDateTime.now()));

        assertEquals(List.of(premier, deuxieme), repository.findByIncidentId(1L));
    }

    @Test
    void findByIncidentId_incidentSansHistorique_retourneListeVide() {
        assertTrue(repository.findByIncidentId(42L).isEmpty());
    }

    @Test
    void findByIncidentId_retourneUneCopie() {
        repository.enregistrer(new ChangementStatut(1L, null, Statut.OUVERT, LocalDateTime.now()));

        repository.findByIncidentId(1L).clear();

        assertEquals(1, repository.findByIncidentId(1L).size());
    }
}
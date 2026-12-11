package ca.cegep.incidents.service;

import ca.cegep.incidents.model.EtatPoste;
import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.model.Priorite;
import ca.cegep.incidents.model.Statut;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncidentRechercheServiceTest {

    @Mock
    private IncidentService incidentService;

    @Mock
    private PosteService posteService;

    @InjectMocks
    private IncidentRechercheService service;

    private Incident incident(Long id, String description, Priorite priorite, Long posteId) {
        return new Incident(id, description, priorite, Statut.OUVERT, posteId, LocalDateTime.now(), null);
    }

    private Incident incidentAvecStatut(Long id, Statut statut) {
        return new Incident(id, "Panne", Priorite.HAUTE, statut, 1L, LocalDateTime.now(), null);
    }

    private Incident incidentSignaleLe(Long id, LocalDate date) {
        return new Incident(id, "Panne", Priorite.HAUTE, Statut.OUVERT, 1L, date.atTime(10, 0), null);
    }

    @Test
    void rechercher_sansCritere_retourneTousLesIncidents() {
        when(incidentService.lister()).thenReturn(List.of(
                incident(1L, "Écran noir", Priorite.HAUTE, 1L),
                incident(2L, "Souris cassée", Priorite.BASSE, 2L)));

        List<Incident> resultat = service.rechercher(null, null, null, null, null, null);

        assertEquals(2, resultat.size());
    }

    @Test
    void rechercher_parPriorite_gardeSeulementLaPrioriteDemandee() {
        when(incidentService.lister()).thenReturn(List.of(
                incident(1L, "Écran noir", Priorite.HAUTE, 1L),
                incident(2L, "Souris cassée", Priorite.BASSE, 2L)));

        List<Incident> resultat = service.rechercher(null, Priorite.HAUTE, null, null, null, null);

        assertEquals(1, resultat.size());
        assertEquals(1L, resultat.get(0).getId());
    }

    @Test
    void rechercher_parStatut_gardeSeulementLeStatutDemande() {
        when(incidentService.lister()).thenReturn(List.of(
                incidentAvecStatut(1L, Statut.OUVERT),
                incidentAvecStatut(2L, Statut.EN_COURS)));

        List<Incident> resultat = service.rechercher(null, null, Statut.EN_COURS, null, null, null);

        assertEquals(1, resultat.size());
        assertEquals(2L, resultat.get(0).getId());
    }

    @Test
    void rechercher_parTexte_ignoreLaCasse() {
        when(incidentService.lister()).thenReturn(List.of(
                incident(1L, "Écran noir", Priorite.HAUTE, 1L),
                incident(2L, "Souris cassée", Priorite.BASSE, 2L)));

        List<Incident> resultat = service.rechercher(null, null, null, null, null, "ÉCRAN");

        assertEquals(1, resultat.size());
        assertEquals(1L, resultat.get(0).getId());
    }

    @Test
    void rechercher_parLocal_gardeLesIncidentsDesPostesDeCeLocal() {
        when(incidentService.lister()).thenReturn(List.of(
                incident(1L, "Écran noir", Priorite.HAUTE, 5L),
                incident(2L, "Souris cassée", Priorite.BASSE, 6L)));
        when(posteService.listerParLocal(1L))
                .thenReturn(List.of(new Poste(5L, "Poste 1", EtatPoste.FONCTIONNEL, 1L)));

        List<Incident> resultat = service.rechercher(1L, null, null, null, null, null);

        assertEquals(1, resultat.size());
        assertEquals(1L, resultat.get(0).getId());
        verify(posteService).listerParLocal(1L);
    }

    @Test
    void rechercher_parPlageDeDates_gardeLesIncidentsSignalesDansLaPlage() {
        when(incidentService.lister()).thenReturn(List.of(
                incidentSignaleLe(1L, LocalDate.of(2026, 12, 1)),
                incidentSignaleLe(2L, LocalDate.of(2026, 12, 10))));

        List<Incident> resultat = service.rechercher(null, null, null,
                LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 15), null);

        assertEquals(1, resultat.size());
        assertEquals(2L, resultat.get(0).getId());
    }

    @Test
    void rechercher_dateDebutApresDateFin_lanceIllegalArgumentException() {
        LocalDate debut = LocalDate.of(2026, 12, 10);
        LocalDate fin = LocalDate.of(2026, 12, 1);

        assertThrows(IllegalArgumentException.class,
                () -> service.rechercher(null, null, null, debut, fin, null));
    }
}
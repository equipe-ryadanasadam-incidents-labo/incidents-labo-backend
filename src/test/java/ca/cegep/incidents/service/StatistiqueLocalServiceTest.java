package ca.cegep.incidents.service;

import ca.cegep.incidents.exception.RessourceIntrouvableException;
import ca.cegep.incidents.model.EtatPoste;
import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Local;
import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.model.Priorite;
import ca.cegep.incidents.model.StatistiquesLocal;
import ca.cegep.incidents.model.Statut;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatistiqueLocalServiceTest {

    @Mock
    private LocalService localService;

    @Mock
    private PosteService posteService;

    @Mock
    private IncidentService incidentService;

    @InjectMocks
    private StatistiqueLocalService service;

    private final Local local = new Local(1L, "S-021", "S");
    private final List<Poste> postes = List.of(
            new Poste(10L, "Poste 1", EtatPoste.FONCTIONNEL, 1L),
            new Poste(11L, "Poste 2", EtatPoste.FONCTIONNEL, 1L));

    private Incident incident(Long id, Statut statut, Long posteId, LocalDateTime signale, LocalDateTime resolu) {
        Incident incident = new Incident(id, "Panne", Priorite.HAUTE, statut, posteId, signale, null);
        incident.setDateResolution(resolu);
        return incident;
    }

    @Test
    void calculer_localSansIncident_retourneDesValeursVides() {
        when(localService.trouver(1L)).thenReturn(local);
        when(posteService.listerParLocal(1L)).thenReturn(postes);
        when(incidentService.lister()).thenReturn(List.of());

        StatistiquesLocal resultat = service.calculer(1L);

        assertEquals(0, resultat.nombreIncidents());
        assertEquals(0, resultat.incidentsOuverts());
        assertNull(resultat.tempsMoyenResolutionHeures());
        assertNull(resultat.posteLePlusSignale());
        assertEquals(0, resultat.signalementsDuPoste());
    }

    @Test
    void calculer_compteSeulementLesIncidentsNonTermines() {
        LocalDateTime maintenant = LocalDateTime.now();
        when(localService.trouver(1L)).thenReturn(local);
        when(posteService.listerParLocal(1L)).thenReturn(postes);
        when(incidentService.lister()).thenReturn(List.of(
                incident(1L, Statut.OUVERT, 10L, maintenant, null),
                incident(2L, Statut.EN_COURS, 10L, maintenant, null),
                incident(3L, Statut.FERME, 11L, maintenant, null),
                incident(4L, Statut.OUVERT, 99L, maintenant, null))); // poste d'un autre local : ignoré

        StatistiquesLocal resultat = service.calculer(1L);

        assertEquals(3, resultat.nombreIncidents());
        assertEquals(2, resultat.incidentsOuverts());
    }

    @Test
    void calculer_tempsMoyenResolution_estLaMoyenneEnHeures() {
        LocalDateTime debut = LocalDateTime.of(2026, 12, 1, 8, 0);
        when(localService.trouver(1L)).thenReturn(local);
        when(posteService.listerParLocal(1L)).thenReturn(postes);
        when(incidentService.lister()).thenReturn(List.of(
                incident(1L, Statut.RESOLU, 10L, debut, debut.plusHours(2)),
                incident(2L, Statut.RESOLU, 11L, debut, debut.plusHours(4)),
                incident(3L, Statut.OUVERT, 11L, debut, null))); // pas encore résolu : ignoré

        StatistiquesLocal resultat = service.calculer(1L);

        assertEquals(3.0, resultat.tempsMoyenResolutionHeures());
    }

    @Test
    void calculer_posteLePlusSignale_estCeluiAvecLePlusDIncidents() {
        LocalDateTime maintenant = LocalDateTime.now();
        when(localService.trouver(1L)).thenReturn(local);
        when(posteService.listerParLocal(1L)).thenReturn(postes);
        when(incidentService.lister()).thenReturn(List.of(
                incident(1L, Statut.OUVERT, 11L, maintenant, null),
                incident(2L, Statut.OUVERT, 11L, maintenant, null),
                incident(3L, Statut.OUVERT, 10L, maintenant, null)));

        StatistiquesLocal resultat = service.calculer(1L);

        assertEquals("Poste 2", resultat.posteLePlusSignale());
        assertEquals(2, resultat.signalementsDuPoste());
        verify(posteService).listerParLocal(1L);
    }

    @Test
    void calculer_postesEnEgalite_listeTousLesPostesEx_aequo() {
        LocalDateTime maintenant = LocalDateTime.now();
        when(localService.trouver(1L)).thenReturn(local);
        when(posteService.listerParLocal(1L)).thenReturn(postes);
        when(incidentService.lister()).thenReturn(List.of(
                incident(1L, Statut.OUVERT, 10L, maintenant, null),
                incident(2L, Statut.OUVERT, 11L, maintenant, null)));

        StatistiquesLocal resultat = service.calculer(1L);

        assertEquals("Poste 1, Poste 2", resultat.posteLePlusSignale());
        assertEquals(1, resultat.signalementsDuPoste());
    }

    @Test
    void calculer_localInexistant_lanceRessourceIntrouvable() {
        when(localService.trouver(99L)).thenThrow(new RessourceIntrouvableException("Local", 99L));

        assertThrows(RessourceIntrouvableException.class, () -> service.calculer(99L));
    }
}
package ca.cegep.incidents.service;

import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Priorite;
import ca.cegep.incidents.model.Statut;
import ca.cegep.incidents.repository.IncidentRepository;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncidentServiceTest {

    @Mock
    private IncidentRepository repository;

    @InjectMocks
    private IncidentService service;

    private Incident incidentAvecStatut(Statut statut) {
        return new Incident(1L, "Écran noir", Priorite.HAUTE, statut, 3L, LocalDateTime.now(), null);
    }

    @Test
    void calculerDelaiCibleHeures_prioriteHaute_estPlafonneA4Heures() {
        IncidentService serviceSansMock = new IncidentService(null);

        int delai = serviceSansMock.calculerDelaiCibleHeures(Priorite.HAUTE, 10);

        assertEquals(4, delai);
    }

    @Test
    void calculerDelaiCibleHeures_prioriteMoyenne_estPlafonneA24Heures() {
        assertEquals(24, service.calculerDelaiCibleHeures(Priorite.MOYENNE, 30));
        assertEquals(5, service.calculerDelaiCibleHeures(Priorite.MOYENNE, 5));
    }

    @Test
    void calculerDelaiCibleHeures_prioriteBasse_estPlafonneA72Heures() {
        assertEquals(72, service.calculerDelaiCibleHeures(Priorite.BASSE, 200));
        assertEquals(5, service.calculerDelaiCibleHeures(Priorite.BASSE, 10));
    }

    @Test
    void calculerDelaiCibleHeures_aucuneHeureEcoulee_retourneZero() {
        assertEquals(0, service.calculerDelaiCibleHeures(Priorite.HAUTE, 0));
    }

    @Test
    @Disabled("À implémenter : changerStatut sur un incident déjà FERME doit lever une exception (bogue à corriger avant ce test)")
    void changerStatut_incidentDejaFerme_lanceIllegalStateException() {
        // Arrange : mock repository.findById(...) retournant un incident avec statut FERME
        // Act + Assert : assertThrows(IllegalStateException.class, () -> ...)
        // Vérifiez aussi que repository.save(...) n'est jamais appelé (verify(repository, never())...)
    }

    @Test
    void creer_incidentValide_estSauvegardeParLeRepository() {
        when(repository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Incident cree = service.creer("Clavier brisé", Priorite.MOYENNE, 2L, null);

        verify(repository).save(any(Incident.class));
        assertEquals(Priorite.MOYENNE, cree.getPriorite());
        assertEquals(Statut.OUVERT, cree.getStatut());
    }

    @Test
    void creer_prioriteNulle_lanceIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.creer("Clavier brisé", null, 2L, null));

        verify(repository, never()).save(any());
    }

    @Test
    void modifier_incidentExistant_metAJourLaPriorite() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.OUVERT)));
        when(repository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Incident modifie = service.modifier(1L, "Écran qui clignote", Priorite.BASSE, 3L, null);

        assertEquals(Priorite.BASSE, modifie.getPriorite());
        assertEquals("Écran qui clignote", modifie.getDescription());
    }

    @Test
    void modifier_prioriteNulle_lanceIllegalArgumentException() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.OUVERT)));

        assertThrows(IllegalArgumentException.class, () -> service.modifier(1L, "Écran", null, 3L, null));

        verify(repository, never()).save(any());
    }

    @Test
    void changerStatut_incidentOuvert_passeAuNouveauStatut() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.OUVERT)));
        when(repository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Incident resultat = service.changerStatut(1L, Statut.EN_COURS);

        assertEquals(Statut.EN_COURS, resultat.getStatut());
    }

    @Test
    void assignerTechnicien_incidentOuvert_passeAAssigneEtFormateLeNom() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.OUVERT)));
        when(repository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Incident resultat = service.assignerTechnicien(1L, "  jEAN ");

        assertEquals(Statut.ASSIGNE, resultat.getStatut());
        assertEquals("Jean", resultat.getTechnicienAssigne());
    }

    @Test
    void assignerTechnicien_incidentDejaAssigne_resteAssigne() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.ASSIGNE)));
        when(repository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals(Statut.ASSIGNE, service.assignerTechnicien(1L, "Marie").getStatut());
    }

    @Test
    void assignerTechnicien_incidentEnCours_resteEnCours() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.EN_COURS)));
        when(repository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals(Statut.EN_COURS, service.assignerTechnicien(1L, "Marie").getStatut());
    }

    @Test
    void assignerTechnicien_incidentResolu_repasseAAssigne() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.RESOLU)));
        when(repository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals(Statut.ASSIGNE, service.assignerTechnicien(1L, "Marie").getStatut());
    }

    @Test
    void assignerTechnicien_nomVide_lanceIllegalArgumentException() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.OUVERT)));

        assertThrows(IllegalArgumentException.class, () -> service.assignerTechnicien(1L, " "));

        verify(repository, never()).save(any());
    }
}
package ca.cegep.incidents.service;

import ca.cegep.incidents.exception.RessourceIntrouvableException;
import ca.cegep.incidents.model.EtatPoste;
import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.model.Priorite;
import ca.cegep.incidents.model.Statut;
import ca.cegep.incidents.model.ChangementStatut;
import ca.cegep.incidents.repository.HistoriqueStatutRepository;
import ca.cegep.incidents.repository.IncidentRepository;
import ca.cegep.incidents.repository.PosteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.List;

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

    @Mock
    private PosteRepository posteRepository;

    @Mock
    private HistoriqueStatutRepository historiqueRepository;

    @InjectMocks
    private IncidentService service;

    private Incident incidentAvecStatut(Statut statut) {
        return new Incident(1L, "Écran noir", Priorite.HAUTE, statut, 3L, LocalDateTime.now(), null);
    }

    private Poste posteExistant(Long id) {
        return new Poste(id, "Poste " + id, EtatPoste.FONCTIONNEL, 1L);
    }

    @Test
    void calculerDelaiCibleHeures_prioriteHaute_estPlafonneA4Heures() {
        IncidentService serviceSansMock = new IncidentService(null, null, null);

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
    void changerStatut_incidentDejaFerme_lanceIllegalStateException() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.FERME)));

        assertThrows(IllegalStateException.class, () -> service.changerStatut(1L, Statut.OUVERT));

        verify(repository, never()).save(any());
    }

    @Test
    void creer_incidentValide_estSauvegardeParLeRepository() {
        when(posteRepository.findById(2L)).thenReturn(Optional.of(posteExistant(2L)));
        when(repository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Incident cree = service.creer("Clavier brisé", Priorite.MOYENNE, 2L, null);

        verify(posteRepository).findById(2L);
        verify(repository).save(any(Incident.class));
        assertEquals(Priorite.MOYENNE, cree.getPriorite());
        assertEquals(Statut.OUVERT, cree.getStatut());
    }

    @Test
    void creer_posteInexistant_lanceRessourceIntrouvableException() {
        when(posteRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(RessourceIntrouvableException.class,
                () -> service.creer("Clavier brisé", Priorite.MOYENNE, 999L, null));

        verify(repository, never()).save(any());
    }

    @Test
    void creer_descriptionVide_lanceIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> service.creer("   ", Priorite.MOYENNE, 2L, null));

        verify(posteRepository, never()).findById(any());
        verify(repository, never()).save(any());
    }

    @Test
    void creer_posteIdNul_lanceIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> service.creer("Clavier brisé", Priorite.MOYENNE, null, null));

        verify(posteRepository, never()).findById(any());
        verify(repository, never()).save(any());
    }

    @Test
    void creer_prioriteNulle_lanceIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> service.creer("Clavier brisé", null, 2L, null));

        verify(repository, never()).save(any());
    }

    @Test
    void modifier_incidentExistant_metAJourLaPriorite() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.OUVERT)));
        when(posteRepository.findById(3L)).thenReturn(Optional.of(posteExistant(3L)));
        when(repository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Incident modifie = service.modifier(1L, "Écran qui clignote", Priorite.BASSE, 3L, null);

        verify(posteRepository).findById(3L);
        assertEquals(Priorite.BASSE, modifie.getPriorite());
        assertEquals("Écran qui clignote", modifie.getDescription());
    }

    @Test
    void modifier_posteInexistant_lanceRessourceIntrouvableException() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.OUVERT)));
        when(posteRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(RessourceIntrouvableException.class,
                () -> service.modifier(1L, "Écran qui clignote", Priorite.BASSE, 999L, null));

        verify(repository, never()).save(any());
    }

    @Test
    void modifier_prioriteNulle_lanceIllegalArgumentException() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.OUVERT)));

        assertThrows(IllegalArgumentException.class, () -> service.modifier(1L, "Écran", null, 3L, null));

        verify(repository, never()).save(any());
    }

    @Test
    void changerStatut_transitionPermise_passeAuStatutSuivant() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.OUVERT)));
        when(repository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Incident resultat = service.changerStatut(1L, Statut.ASSIGNE);

        assertEquals(Statut.ASSIGNE, resultat.getStatut());
    }

    @Test
    void changerStatut_transitionSautee_lanceIllegalStateException() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.OUVERT)));

        assertThrows(IllegalStateException.class, () -> service.changerStatut(1L, Statut.RESOLU));

        verify(repository, never()).save(any());
    }

    @Test
    void changerStatut_statutNul_lanceIllegalArgumentException() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.OUVERT)));

        assertThrows(IllegalArgumentException.class, () -> service.changerStatut(1L, null));

        verify(repository, never()).save(any());
    }

    @Test
    void modifier_incidentFerme_lanceIllegalStateException() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.FERME)));

        assertThrows(IllegalStateException.class,
                () -> service.modifier(1L, "Écran", Priorite.BASSE, 3L, null));

        verify(repository, never()).save(any());
    }

    @Test
    void assignerTechnicien_incidentFerme_lanceIllegalStateException() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.FERME)));

        assertThrows(IllegalStateException.class, () -> service.assignerTechnicien(1L, "Marie"));

        verify(repository, never()).save(any());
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

    @Test
    void creer_enregistreLeStatutInitialDansLHistorique() {
        when(posteRepository.findById(2L)).thenReturn(Optional.of(posteExistant(2L)));
        when(repository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ArgumentCaptor<ChangementStatut> captor = ArgumentCaptor.forClass(ChangementStatut.class);

        service.creer("Clavier brisé", Priorite.MOYENNE, 2L, null);

        verify(historiqueRepository).enregistrer(captor.capture());
        assertEquals(null, captor.getValue().ancienStatut());
        assertEquals(Statut.OUVERT, captor.getValue().nouveauStatut());
    }

    @Test
    void changerStatut_enregistreLaTransitionDansLHistorique() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.OUVERT)));
        when(repository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ArgumentCaptor<ChangementStatut> captor = ArgumentCaptor.forClass(ChangementStatut.class);

        service.changerStatut(1L, Statut.ASSIGNE);

        verify(historiqueRepository).enregistrer(captor.capture());
        assertEquals(1L, captor.getValue().incidentId());
        assertEquals(Statut.OUVERT, captor.getValue().ancienStatut());
        assertEquals(Statut.ASSIGNE, captor.getValue().nouveauStatut());
    }

    @Test
    void assignerTechnicien_statutInchange_nEnregistreRienDansLHistorique() {
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.ASSIGNE)));
        when(repository.save(any(Incident.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.assignerTechnicien(1L, "Marie");

        verify(historiqueRepository, never()).enregistrer(any());
    }

    @Test
    void historique_incidentExistant_retourneLesChangements() {
        ChangementStatut changement = new ChangementStatut(1L, Statut.OUVERT, Statut.ASSIGNE, LocalDateTime.now());
        when(repository.findById(1L)).thenReturn(Optional.of(incidentAvecStatut(Statut.ASSIGNE)));
        when(historiqueRepository.findByIncidentId(1L)).thenReturn(List.of(changement));

        List<ChangementStatut> resultat = service.historique(1L);

        assertEquals(List.of(changement), resultat);
    }

    @Test
    void historique_incidentInexistant_lanceRessourceIntrouvableException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RessourceIntrouvableException.class, () -> service.historique(99L));
    }
}
package ca.cegep.incidents.service;

import ca.cegep.incidents.exception.RessourceIntrouvableException;
import ca.cegep.incidents.model.EtatPoste;
import ca.cegep.incidents.model.Local;
import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.repository.LocalRepository;
import ca.cegep.incidents.repository.PosteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PosteServiceTest {

    @Mock
    private PosteRepository repository;

    @Mock
    private LocalRepository localRepository;

    @InjectMocks
    private PosteService service;

    @Test
    void creer_localExistant_sauvegardeLePosteAvecSonEtat() {
        when(localRepository.findById(1L)).thenReturn(Optional.of(new Local(1L, "S-021", "S")));
        when(repository.save(any(Poste.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Poste cree = service.creer("Poste 9", EtatPoste.HORS_SERVICE, 1L);

        assertEquals(EtatPoste.HORS_SERVICE, cree.getEtat());
        verify(repository).save(any(Poste.class));
    }

    @Test
    void creer_localInexistant_lanceRessourceIntrouvableException() {
        when(localRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RessourceIntrouvableException.class,
                () -> service.creer("Poste 9", EtatPoste.FONCTIONNEL, 99L));

        verify(repository, never()).save(any());
    }

    @Test
    void changerEtat_posteExistant_metAJourLEtat() {
        when(repository.findById(1L)).thenReturn(Optional.of(new Poste(1L, "Poste 1", EtatPoste.FONCTIONNEL, 1L)));
        when(repository.save(any(Poste.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Poste resultat = service.changerEtat(1L, EtatPoste.HORS_SERVICE);

        assertEquals(EtatPoste.HORS_SERVICE, resultat.getEtat());
    }
}
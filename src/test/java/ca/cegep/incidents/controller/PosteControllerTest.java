package ca.cegep.incidents.controller;

import ca.cegep.incidents.exception.GestionnaireErreurs;
import ca.cegep.incidents.model.EtatPoste;
import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.service.PosteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PosteControllerTest {

    @Mock
    private PosteService service;

    private MockMvc mockMvc;

    @BeforeEach
    void preparer() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PosteController(service))
                .setControllerAdvice(new GestionnaireErreurs())
                .build();
    }

    @Test
    void creer_sansEtat_utiliseFonctionnelParDefaut() throws Exception {
        when(service.creer("Poste 9", EtatPoste.FONCTIONNEL, 1L))
                .thenReturn(new Poste(7L, "Poste 9", EtatPoste.FONCTIONNEL, 1L));

        mockMvc.perform(post("/api/postes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numero\":\"Poste 9\",\"localId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.etat").value("FONCTIONNEL"));
    }

    @Test
    void creer_avecEtat_utiliseLEtatRecu() throws Exception {
        when(service.creer("Poste 9", EtatPoste.HORS_SERVICE, 1L))
                .thenReturn(new Poste(7L, "Poste 9", EtatPoste.HORS_SERVICE, 1L));

        mockMvc.perform(post("/api/postes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numero\":\"Poste 9\",\"etat\":\"HORS_SERVICE\",\"localId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.etat").value("HORS_SERVICE"));
    }

    @Test
    void changerEtat_etatValide_retourne200() throws Exception {
        when(service.changerEtat(1L, EtatPoste.HORS_SERVICE))
                .thenReturn(new Poste(1L, "Poste 1", EtatPoste.HORS_SERVICE, 1L));

        mockMvc.perform(patch("/api/postes/1/etat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"etat\":\"HORS_SERVICE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.etat").value("HORS_SERVICE"));
    }

    @Test
    void changerEtat_etatInvalide_retourne400() throws Exception {
        mockMvc.perform(patch("/api/postes/1/etat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"etat\":\"CASSE\"}"))
                .andExpect(status().isBadRequest());

        verify(service, never()).changerEtat(any(), any());
    }
}
package ca.cegep.incidents.controller;

import ca.cegep.incidents.exception.GestionnaireErreurs;
import ca.cegep.incidents.exception.RessourceIntrouvableException;
import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Priorite;
import ca.cegep.incidents.model.Statut;
import ca.cegep.incidents.service.IncidentExportService;
import ca.cegep.incidents.service.IncidentService;
import ca.cegep.incidents.service.IncidentRechercheService;
import ca.cegep.incidents.model.ChangementStatut;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import java.util.List;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class IncidentControllerTest {

    @Mock
    private IncidentService service;

    @Mock
    private IncidentRechercheService rechercheService;

    @Mock
    private IncidentExportService exportService;

    private MockMvc mockMvc;

    @BeforeEach
    void preparer() {
        mockMvc = MockMvcBuilders.standaloneSetup(new IncidentController(service, rechercheService, exportService))
                .setControllerAdvice(new GestionnaireErreurs())
                .build();
    }

    private Incident incident(Priorite priorite, Statut statut) {
        return new Incident(1L, "Écran noir", priorite, statut, 3L, null, null);
    }

    @Test
    void creer_prioriteValide_retourne201AvecLaPriorite() throws Exception {
        when(service.creer("Écran noir", Priorite.HAUTE, 3L, null)).thenReturn(incident(Priorite.HAUTE, Statut.OUVERT));

        mockMvc.perform(post("/api/incidents")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"Écran noir\",\"priorite\":\"HAUTE\",\"posteId\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.priorite").value("HAUTE"))
                .andExpect(jsonPath("$.statut").value("OUVERT"));
    }

    @Test
    void creer_prioriteAbsente_passeNullAuService() throws Exception {
        when(service.creer(eq("Écran noir"), isNull(), eq(3L), isNull()))
                .thenThrow(new IllegalArgumentException("La priorité est obligatoire"));

        mockMvc.perform(post("/api/incidents")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"Écran noir\",\"posteId\":3}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void creer_prioriteInvalide_retourne400() throws Exception {
        mockMvc.perform(post("/api/incidents")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"Écran noir\",\"priorite\":\"URGENTE\",\"posteId\":3}"))
                .andExpect(status().isBadRequest());

        verify(service, never()).creer(any(), any(), any(), any());
    }

    @Test
    void creer_posteInexistant_retourne404() throws Exception {
        when(service.creer("Écran noir", Priorite.HAUTE, 999L, null))
                .thenThrow(new RessourceIntrouvableException("Poste", 999L));

        mockMvc.perform(post("/api/incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Écran noir\",\"priorite\":\"HAUTE\",\"posteId\":999}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erreur").exists());
    }

    @Test
    void modifier_prioriteValide_retourne200() throws Exception {
        when(service.modifier(1L, "Écran noir", Priorite.BASSE, 3L, null))
                .thenReturn(incident(Priorite.BASSE, Statut.OUVERT));

        mockMvc.perform(put("/api/incidents/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"Écran noir\",\"priorite\":\"BASSE\",\"posteId\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priorite").value("BASSE"));
    }

    @Test
    void modifier_prioriteAbsente_passeNullAuService() throws Exception {
        when(service.modifier(eq(1L), eq("Écran noir"), isNull(), eq(3L), isNull()))
                .thenThrow(new IllegalArgumentException("La priorité est obligatoire"));

        mockMvc.perform(put("/api/incidents/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"Écran noir\",\"posteId\":3}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void changerStatut_statutValide_retourne200() throws Exception {
        when(service.changerStatut(1L, Statut.EN_COURS)).thenReturn(incident(Priorite.HAUTE, Statut.EN_COURS));

        mockMvc.perform(patch("/api/incidents/1/statut")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"statut\":\"EN_COURS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("EN_COURS"));
    }

    @Test
    void changerStatut_statutInvalide_retourne400() throws Exception {
        mockMvc.perform(patch("/api/incidents/1/statut")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"statut\":\"PERDU\"}"))
                .andExpect(status().isBadRequest());

        verify(service, never()).changerStatut(any(), any());
    }

    @Test
    void historique_retourneLaListeDesChangements() throws Exception {
        when(service.historique(1L)).thenReturn(List.of(
                new ChangementStatut(1L, Statut.OUVERT, Statut.ASSIGNE, null)));

        mockMvc.perform(get("/api/incidents/1/historique"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ancienStatut").value("OUVERT"))
                .andExpect(jsonPath("$[0].nouveauStatut").value("ASSIGNE"));
    }

    @Test
    void exporterCsv_retourneFichierCsvAvecEntetes() throws Exception {
        String contenuCsv = "id,description,priorite,statut,local,poste,technicienAssigne,dateSignalement,dateResolution\n";
        when(exportService.exporterCsv(1L, Priorite.HAUTE, Statut.OUVERT, null, null, "écran"))
                .thenReturn(contenuCsv);

        mockMvc.perform(get("/api/incidents/export")
                        .param("localId", "1")
                        .param("priorite", "HAUTE")
                        .param("statut", "OUVERT")
                        .param("texteRecherche", "écran"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"incidents.csv\""))
                .andExpect(content().string(contenuCsv));
    }
}
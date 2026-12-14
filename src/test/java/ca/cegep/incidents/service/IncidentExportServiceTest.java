package ca.cegep.incidents.service;

import ca.cegep.incidents.model.EtatPoste;
import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Local;
import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.model.Priorite;
import ca.cegep.incidents.model.Statut;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncidentExportServiceTest {

    @Mock
    private IncidentRechercheService rechercheService;

    @Mock
    private PosteService posteService;

    @Mock
    private LocalService localService;

    @InjectMocks
    private IncidentExportService exportService;

    @Test
    void exporterCsv_avecIncidents_genereEnteteEtLignesFormatees() {
        Incident incident = new Incident(
                1L,
                "Écran noir, câble \"HDMI\" brisé",
                Priorite.HAUTE,
                Statut.RESOLU,
                10L,
                LocalDateTime.of(2026, 12, 10, 9, 30),
                "Jean");
        incident.setDateResolution(LocalDateTime.of(2026, 12, 10, 11, 0));

        when(rechercheService.rechercher(null, Priorite.HAUTE, null, null, null, null))
                .thenReturn(List.of(incident));
        when(posteService.lister()).thenReturn(List.of(new Poste(10L, "Poste 1", EtatPoste.FONCTIONNEL, 20L)));
        when(localService.lister()).thenReturn(List.of(new Local(20L, "S-021", "S")));

        String csv = exportService.exporterCsv(null, Priorite.HAUTE, null, null, null, null);

        String attendu = "id,description,priorite,statut,local,poste,technicienAssigne,dateSignalement,dateResolution\n"
                + "1,\"Écran noir, câble \"\"HDMI\"\" brisé\",HAUTE,RESOLU,S-021,Poste 1,Jean,2026-12-10T09:30,2026-12-10T11:00\n";
        assertEquals(attendu, csv);
        verify(rechercheService).rechercher(null, Priorite.HAUTE, null, null, null, null);
    }

    @Test
    void exporterCsv_aucunIncident_retourneSeulementEntete() {
        when(rechercheService.rechercher(null, null, null, null, null, null)).thenReturn(List.of());
        when(posteService.lister()).thenReturn(List.of());
        when(localService.lister()).thenReturn(List.of());

        String csv = exportService.exporterCsv(null, null, null, null, null, null);

        assertEquals(
                "id,description,priorite,statut,local,poste,technicienAssigne,dateSignalement,dateResolution\n",
                csv);
    }

    @Test
    void exporterCsv_champsNulsEtPosteInconnu_laisseChampsVides() {
        Incident incident = new Incident(
                2L,
                "Clavier manquant",
                Priorite.BASSE,
                Statut.OUVERT,
                999L,
                LocalDateTime.of(2026, 12, 11, 14, 0),
                null);

        when(rechercheService.rechercher(null, null, null, null, null, null)).thenReturn(List.of(incident));
        when(posteService.lister()).thenReturn(List.of());
        when(localService.lister()).thenReturn(List.of());

        String csv = exportService.exporterCsv(null, null, null, null, null, null);

        String attendu = "id,description,priorite,statut,local,poste,technicienAssigne,dateSignalement,dateResolution\n"
                + "2,Clavier manquant,BASSE,OUVERT,,,,2026-12-11T14:00,\n";
        assertEquals(attendu, csv);
    }
}

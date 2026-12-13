package ca.cegep.incidents.service;

import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Local;
import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.model.Priorite;
import ca.cegep.incidents.model.Statut;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Exporte les incidents filtrés au format CSV. */
@Service
public class IncidentExportService {

    private static final String ENTETE_CSV =
            "id,description,priorite,statut,local,poste,technicienAssigne,dateSignalement,dateResolution";

    private final IncidentRechercheService rechercheService;
    private final PosteService posteService;
    private final LocalService localService;

    public IncidentExportService(
            IncidentRechercheService rechercheService,
            PosteService posteService,
            LocalService localService) {
        this.rechercheService = rechercheService;
        this.posteService = posteService;
        this.localService = localService;
    }

    public String exporterCsv(
            Long localId,
            Priorite priorite,
            Statut statut,
            LocalDate dateSignalementDebut,
            LocalDate dateSignalementFin,
            String texteRecherche) {
        List<Incident> incidents = rechercheService.rechercher(
                localId, priorite, statut, dateSignalementDebut, dateSignalementFin, texteRecherche);
        Map<Long, Poste> postesParId = posteService.lister().stream()
                .collect(Collectors.toMap(Poste::getId, Function.identity(), (a, b) -> a));
        Map<Long, Local> locauxParId = localService.lister().stream()
                .collect(Collectors.toMap(Local::getId, Function.identity(), (a, b) -> a));

        StringBuilder csv = new StringBuilder(ENTETE_CSV).append('\n');
        for (Incident incident : incidents) {
            csv.append(formaterLigne(incident, postesParId, locauxParId)).append('\n');
        }
        return csv.toString();
    }

    private String formaterLigne(Incident incident, Map<Long, Poste> postesParId, Map<Long, Local> locauxParId) {
        Poste poste = postesParId.get(incident.getPosteId());
        Local local = poste == null ? null : locauxParId.get(poste.getLocalId());
        return String.join(",",
                echapperCsv(incident.getId()),
                echapperCsv(incident.getDescription()),
                echapperCsv(incident.getPriorite()),
                echapperCsv(incident.getStatut()),
                echapperCsv(local == null ? "" : local.getNom()),
                echapperCsv(poste == null ? "" : poste.getNumero()),
                echapperCsv(incident.getTechnicienAssigne()),
                echapperCsv(incident.getDateSignalement()),
                echapperCsv(incident.getDateResolution()));
    }

    private String echapperCsv(Object valeur) {
        if (valeur == null) {
            return "";
        }
        String texte = valeur.toString();
        if (texte.contains(",") || texte.contains("\"") || texte.contains("\n") || texte.contains("\r")) {
            return "\"" + texte.replace("\"", "\"\"") + "\"";
        }
        return texte;
    }
}

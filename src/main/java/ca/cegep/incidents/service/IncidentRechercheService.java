package ca.cegep.incidents.service;

import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.model.Priorite;
import ca.cegep.incidents.model.Statut;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service 
public class IncidentRechercheService {
    
    private final IncidentService incidentService;
    private final PosteService posteService;

    public IncidentRechercheService(IncidentService incidentService, PosteService posteService) {
        this.incidentService = incidentService;
        this.posteService = posteService;
    }

    public List<Incident> rechercher(
            Long localId,
            Priorite priorite,
            Statut statut,
            LocalDate dateSignalementDebut,
            LocalDate dateSignalementFin,
            String texteRecherche) {
        if (dateSignalementDebut != null && dateSignalementFin != null && dateSignalementDebut.isAfter(dateSignalementFin)) {
            throw new IllegalArgumentException("La date de début doit précéder la date de fin");
        }
        Set<Long> postesDuLocal = idsDesPostes(localId);
        String motCherche = texteRecherche == null ? "" : texteRecherche.trim().toLowerCase();

        return incidentService.lister().stream()
                .filter(incident -> postesDuLocal == null || postesDuLocal.contains(incident.getPosteId()))
                .filter(incident -> statut == null || statut == incident.getStatut())
                .filter(incident -> priorite == null || priorite == incident.getPriorite())
                .filter(incident -> dateSignalementDebut == null || !incident.getDateSignalement().toLocalDate().isBefore(dateSignalementDebut))
                .filter(incident -> dateSignalementFin == null || !incident.getDateSignalement().toLocalDate().isAfter(dateSignalementFin))
                .filter(incident -> incident.getDescription().toLowerCase().contains(motCherche))
                .collect(Collectors.toList());
    }

    private Set<Long> idsDesPostes(Long localId) {
        if (localId == null) {
            return null;
        }
        return posteService.listerParLocal(localId).stream()
                .map(Poste::getId)
                .collect(Collectors.toSet());
    }
}
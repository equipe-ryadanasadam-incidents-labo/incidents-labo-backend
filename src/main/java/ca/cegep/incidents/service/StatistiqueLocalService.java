package ca.cegep.incidents.service;

import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Local;
import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.model.StatistiquesLocal;
import ca.cegep.incidents.model.Statut;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.stream.Collectors;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** Calcule les statistiques des incidents d'un local. */
@Service
public class StatistiqueLocalService {

    private final LocalService localService;
    private final PosteService posteService;
    private final IncidentService incidentService;

    public StatistiqueLocalService(LocalService localService, PosteService posteService,
            IncidentService incidentService) {
        this.localService = localService;
        this.posteService = posteService;
        this.incidentService = incidentService;
    }

    public StatistiquesLocal calculer(Long localId) {
        Local local = localService.trouver(localId);
        List<Poste> postes = posteService.listerParLocal(localId);
        List<Incident> incidents = incidentsDesPostes(postes);

        long ouverts = incidents.stream().filter(i -> !estTermine(i)).count();
        long maximum = postes.stream().mapToLong(p -> compterIncidents(p, incidents)).max().orElse(0);
        List<Poste> postesSignales = postesAvecIncidents(postes, incidents, maximum);

        String noms = postesSignales.isEmpty() ? null
                : postesSignales.stream().map(Poste::getNumero).collect(Collectors.joining(", "));

        return new StatistiquesLocal(
                local.getId(),
                local.getNom(),
                incidents.size(),
                ouverts,
                tempsMoyenResolutionHeures(incidents),
                noms,
                maximum);
    }

    private List<Incident> incidentsDesPostes(List<Poste> postes) {
        Set<Long> idsPostes = postes.stream().map(Poste::getId).collect(Collectors.toSet());
        return incidentService.lister().stream()
                .filter(i -> idsPostes.contains(i.getPosteId()))
                .collect(Collectors.toList());
    }

    // Un incident est terminé quand il est résolu ou fermé.
    private boolean estTermine(Incident incident) {
        return incident.getStatut() == Statut.RESOLU || incident.getStatut() == Statut.FERME;
    }

    // Moyenne (en heures, arrondie à 0,1) entre le signalement et la résolution.
    // Retourne null s'il n'y a aucun incident résolu.
    private Double tempsMoyenResolutionHeures(List<Incident> incidents) {
        OptionalDouble moyenne = incidents.stream()
                .filter(i -> i.getDateResolution() != null)
                .mapToDouble(this::heuresDeResolution)
                .average();
        if (moyenne.isEmpty()) {
            return null;
        }
        return Math.round(moyenne.getAsDouble() * 10) / 10.0;
    }

    private double heuresDeResolution(Incident incident) {
        ZoneId fuseau = ZoneId.systemDefault();
        ZonedDateTime signale = incident.getDateSignalement().atZone(fuseau);
        ZonedDateTime resolu = incident.getDateResolution().atZone(fuseau);
        return Duration.between(signale, resolu).toMinutes() / 60.0;
    }

    // Nombre d'incidents signalés sur un poste.
    private long compterIncidents(Poste poste, List<Incident> incidents) {
        return incidents.stream().filter(i -> Objects.equals(i.getPosteId(), poste.getId())).count();
    }

    // Tous les postes qui ont exactement 'maximum' incidents (plusieurs en cas d'égalité).
    // Retourne une liste vide s'il n'y a aucun incident.
    private List<Poste> postesAvecIncidents(List<Poste> postes, List<Incident> incidents, long maximum) {
        if (maximum == 0) {
            return List.of();
        }
        return postes.stream()
                .filter(p -> compterIncidents(p, incidents) == maximum)
                .collect(Collectors.toList());
    }
}
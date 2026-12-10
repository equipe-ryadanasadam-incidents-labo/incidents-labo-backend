package ca.cegep.incidents.service;

import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Local;
import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.model.StatistiquesLocal;
import ca.cegep.incidents.model.Statut;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.stream.Collectors;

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
        Map<Long, Long> nombreParPoste = compterParPoste(incidents);
        List<Poste> postesSignales = postesLesPlusSignales(postes, nombreParPoste);

        String noms = postesSignales.isEmpty() ? null
                : postesSignales.stream().map(Poste::getNumero).collect(Collectors.joining(", "));
        long signalements = postesSignales.isEmpty() ? 0 : nombreParPoste.getOrDefault(postesSignales.get(0).getId(), 0L);

        return new StatistiquesLocal(
                local.getId(),
                local.getNom(),
                incidents.size(),
                ouverts,
                tempsMoyenResolutionHeures(incidents),
                noms,
                signalements);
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
                .mapToDouble(i -> Duration.between(i.getDateSignalement(), i.getDateResolution()).toMinutes() / 60.0)
                .average();
        return moyenne.isPresent() ? Math.round(moyenne.getAsDouble() * 10) / 10.0 : null;
    }

    // Nombre d'incidents par poste : { idDuPoste -> nombre }.
    private Map<Long, Long> compterParPoste(List<Incident> incidents) {
        return incidents.stream()
                .collect(Collectors.groupingBy(Incident::getPosteId, Collectors.counting()));
    }

    // Tous les postes qui ont le maximum d'incidents (plusieurs en cas d'égalité).
    // Retourne une liste vide s'il n'y a aucun incident.
    private List<Poste> postesLesPlusSignales(List<Poste> postes, Map<Long, Long> nombreParPoste) {
        long maximum = nombreParPoste.values().stream().max(Long::compare).orElse(0L);
        if (maximum == 0) {
            return List.of();
        }
        return postes.stream()
                .filter(p -> nombreParPoste.getOrDefault(p.getId(), 0L) == maximum)
                .collect(Collectors.toList());
    }
}
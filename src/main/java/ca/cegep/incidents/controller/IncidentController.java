package ca.cegep.incidents.controller;

import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Priorite;
import ca.cegep.incidents.model.Statut;
import ca.cegep.incidents.model.ChangementStatut;
import ca.cegep.incidents.service.IncidentService;
import ca.cegep.incidents.service.IncidentRechercheService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.List;
import java.util.Map;
import java.time.LocalDate;

/** CONTRÔLEUR REST : signalement et suivi des incidents. */
@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService service;
    private final IncidentRechercheService rechercheService;

    public IncidentController(IncidentService service, IncidentRechercheService rechercheService) {
        this.service = service;
        this.rechercheService = rechercheService;
    }

    @GetMapping
    public List<Incident> lister(
            @RequestParam(required = false) Long localId,
            @RequestParam(required = false) Priorite priorite,
            @RequestParam(required = false) Statut statut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateSignalementDebut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateSignalementFin,
            @RequestParam(required = false) String texteRecherche) {
        return rechercheService.rechercher(localId, priorite, statut, dateSignalementDebut, dateSignalementFin,
                texteRecherche);
    }

    @GetMapping("/{id}")
    public Incident trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Incident creer(@RequestBody Map<String, Object> corps) {
        String description = (String) corps.get("description");
        Priorite priorite = corps.get("priorite") == null ? null : Priorite.valueOf((String) corps.get("priorite"));
        Long posteId = Long.valueOf(corps.get("posteId").toString());
        String technicienAssigne = (String) corps.get("technicienAssigne");
        return service.creer(description, priorite, posteId, technicienAssigne);
    }

    @PutMapping("/{id}")
    public Incident modifier(@PathVariable Long id, @RequestBody Map<String, Object> corps) {
        String description = (String) corps.get("description");
        Priorite priorite = corps.get("priorite") == null ? null : Priorite.valueOf((String) corps.get("priorite"));
        Long posteId = Long.valueOf(corps.get("posteId").toString());
        String technicienAssigne = (String) corps.get("technicienAssigne");
        return service.modifier(id, description, priorite, posteId, technicienAssigne);
    }

    @PatchMapping("/{id}/statut")
    public Incident changerStatut(@PathVariable Long id, @RequestBody Map<String, String> corps) {
        return service.changerStatut(id, Statut.valueOf(corps.get("statut")));
    }

    @GetMapping("/{id}/historique")
    public List<ChangementStatut> historique(@PathVariable Long id) {
        return service.historique(id);
    }

    @PatchMapping("/{id}/assigner")
    public Incident assignerTechnicien(@PathVariable Long id, @RequestBody Map<String, String> corps) {
        return service.assignerTechnicien(id, corps.get("technicien"));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    @GetMapping("/{id}/delai-cible")
    public Map<String, Integer> delaiCible(@PathVariable Long id, @RequestParam int heuresEcoulees) {
        Incident incident = service.trouver(id);
        return Map.of("delaiCibleHeures", service.calculerDelaiCibleHeures(incident.getPriorite(), heuresEcoulees));
    }
}

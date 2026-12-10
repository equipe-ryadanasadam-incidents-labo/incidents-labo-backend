package ca.cegep.incidents.repository;

import ca.cegep.incidents.model.ChangementStatut;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class HistoriqueStatutRepository {

    private final Map<Long, List<ChangementStatut>> historiques = new HashMap<>();

    public void enregistrer(ChangementStatut changement) {
        historiques.computeIfAbsent(changement.incidentId(), id -> new ArrayList<>()).add(changement);
    }

    public List<ChangementStatut> findByIncidentId(Long incidentId) {
        return new ArrayList<>(historiques.getOrDefault(incidentId, List.of()));
    }
}
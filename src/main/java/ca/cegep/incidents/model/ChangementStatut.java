package ca.cegep.incidents.model;

import java.time.LocalDateTime;

public record ChangementStatut(Long incidentId, Statut ancienStatut, Statut nouveauStatut,
        LocalDateTime dateChangement) {
}
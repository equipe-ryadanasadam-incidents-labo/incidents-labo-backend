package ca.cegep.incidents.model;

public record StatistiquesLocal(
        Long localId,
        String nomLocal,
        int nombreIncidents,
        long incidentsOuverts,
        Double tempsMoyenResolutionHeures,
        String posteLePlusSignale,
        long signalementsDuPoste) {
}

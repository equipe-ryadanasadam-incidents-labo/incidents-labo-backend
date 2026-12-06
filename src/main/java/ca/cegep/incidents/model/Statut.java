package ca.cegep.incidents.model;

public enum Statut {
    OUVERT,
    ASSIGNE,
    EN_COURS,
    RESOLU,
    FERME;

    public Statut suivant() {
        return switch (this) {
            case OUVERT -> ASSIGNE;
            case ASSIGNE -> EN_COURS;
            case EN_COURS -> RESOLU;
            case RESOLU -> FERME;
            case FERME -> null;
        };
    }

    public boolean peutPasserA(Statut nouveauStatut) {
        return nouveauStatut != null && nouveauStatut == suivant();
    }
}
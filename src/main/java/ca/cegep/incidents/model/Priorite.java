package ca.cegep.incidents.model;

/** Niveau de priorité d'un incident et délai cible maximal de résolution (en heures). */
public enum Priorite {
    BASSE(1, 2, 72),
    MOYENNE(1, 1, 24),
    HAUTE(2, 1, 4);

    private final int multiplicateur;
    private final int diviseur;
    private final int plafondHeures;

    Priorite(int multiplicateur, int diviseur, int plafondHeures) {
        this.multiplicateur = multiplicateur;
        this.diviseur = diviseur;
        this.plafondHeures = plafondHeures;
    }

    /** Calcule le délai cible selon la priorité sans jamais dépasser son plafond. */
    public int calculerDelaiCibleHeures(int heuresEcoulees) {
        if (heuresEcoulees <= 0) {
            return 0;
        }
        return Math.min(heuresEcoulees * multiplicateur / diviseur, plafondHeures);
    }
}
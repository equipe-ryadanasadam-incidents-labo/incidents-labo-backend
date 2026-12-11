package ca.cegep.incidents.service;

import ca.cegep.incidents.exception.RessourceIntrouvableException;
import ca.cegep.incidents.model.Incident;
import ca.cegep.incidents.model.Priorite;
import ca.cegep.incidents.model.Statut;
import ca.cegep.incidents.model.ChangementStatut;
import ca.cegep.incidents.repository.HistoriqueStatutRepository;
import ca.cegep.incidents.repository.IncidentRepository;
import ca.cegep.incidents.repository.PosteRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/** Logique métier des incidents. */
@Service
public class IncidentService {

    private final IncidentRepository repository;
    private final PosteRepository posteRepository;
    private final HistoriqueStatutRepository historiqueRepository;

    public IncidentService(IncidentRepository repository,
            PosteRepository posteRepository,
            HistoriqueStatutRepository historiqueRepository) {
        this.repository = repository;
        this.posteRepository = posteRepository;
        this.historiqueRepository = historiqueRepository;
    }

    public List<Incident> lister() {
        return repository.findAll();
    }

    public Incident trouver(Long id) {
        return repository.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Incident", id));
    }


    public Incident creer(String description, Priorite priorite, Long posteId, String technicienAssigne) {
        verifier(description, priorite, posteId);
        Incident incident = new Incident(null, description, priorite, Statut.OUVERT, posteId,
                LocalDateTime.now(), technicienAssigne);
        Incident sauvegarde = repository.save(incident);
        enregistrerChangement(sauvegarde.getId(), null, Statut.OUVERT);
        return sauvegarde;
    }

    public Incident modifier(Long id, String description, Priorite priorite, Long posteId, String technicienAssigne) {
        Incident incident = trouver(id);
        verifierNonFerme(incident);
        verifier(description, priorite, posteId);
        incident.setDescription(description);
        incident.setPriorite(priorite);
        incident.setPosteId(posteId);
        incident.setTechnicienAssigne(technicienAssigne);
        return repository.save(incident);
    }

    public void verifier(String description, Priorite priorite, Long posteId) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("La description est obligatoire");
        }
        if (priorite == null) {
            throw new IllegalArgumentException("La priorité est obligatoire");
        }
        if (posteId == null) {
            throw new IllegalArgumentException("Le posteId est obligatoire");
        }
        posteRepository.findById(posteId).orElseThrow(() -> new RessourceIntrouvableException("Poste", posteId));
    }

    public void supprimer(Long id) {
        trouver(id);
        repository.deleteById(id);
    }

    public Incident changerStatut(Long id, Statut nouveauStatut) {
        Incident incident = trouver(id);
        verifierNonFerme(incident);
        if (nouveauStatut == null) {
            throw new IllegalArgumentException("Le statut est obligatoire");
        }
        if (!incident.getStatut().peutPasserA(nouveauStatut)) {
            throw new IllegalStateException("Transition de statut invalide : "
                    + incident.getStatut() + " vers " + nouveauStatut);
        }
        Statut ancienStatut = incident.getStatut();
        incident.setStatut(nouveauStatut);
        if (nouveauStatut == Statut.RESOLU && incident.getDateResolution() == null) {
            incident.setDateResolution(LocalDateTime.now());
        }
        Incident sauvegarde = repository.save(incident);
        enregistrerChangement(sauvegarde.getId(), ancienStatut, nouveauStatut);
        return sauvegarde;
    }

    /**
     * Assigne un technicien à un incident et met à jour son statut.
     * Code smell volontaire (semaine 6) : Long Method — cette méthode mélange
     * validation,
     * mise en forme du nom, journalisation et transition de statut, au lieu de
     * déléguer
     * chacune de ces responsabilités à une méthode dédiée.
     */
    public Incident assignerTechnicien(Long id, String technicien) {
        Incident incident = trouver(id);
        verifierNonFerme(incident);
        Statut ancienStatut = incident.getStatut();
        if (technicien == null || technicien.isBlank()) {
            throw new IllegalArgumentException("Le nom du technicien est obligatoire");
        }

        String nomNettoye = technicien.trim();
        StringBuilder nomMisEnForme = new StringBuilder();
        for (int i = 0; i < nomNettoye.length(); i++) {
            char caractere = nomNettoye.charAt(i);
            if (i == 0) {
                nomMisEnForme.append(Character.toUpperCase(caractere));
            } else {
                nomMisEnForme.append(Character.toLowerCase(caractere));
            }
        }

        incident.setTechnicienAssigne(nomMisEnForme.toString());

        if (incident.getStatut() == Statut.OUVERT) {
            incident.setStatut(Statut.ASSIGNE);
        } else if (incident.getStatut() == Statut.ASSIGNE) {
            incident.setStatut(Statut.ASSIGNE);
        } else if (incident.getStatut() == Statut.EN_COURS) {
            incident.setStatut(Statut.EN_COURS);
        } else {
            incident.setStatut(Statut.ASSIGNE);
        }

        System.out.println("Technicien " + incident.getTechnicienAssigne()
                + " assigné à l'incident #" + incident.getId());

        Incident sauvegarde = repository.save(incident);
        enregistrerChangement(sauvegarde.getId(), ancienStatut, sauvegarde.getStatut());
        return sauvegarde;
    }

    /**
     * Calcule le délai cible de résolution (en heures) selon la priorité, plafonné.
     * Deux smells volontaires (semaine 6) : nombres magiques (plafonds/facteurs
     * codés en dur)
     * et chaîne de conditions répétée sur une String (la même structure « facteur ×
     * heures,
     * plafonné » est répétée 3 fois). À réusiner avec des constantes nommées et un
     * enum Priorite
     * (voir aussi le smell Primitive Obsession documenté sur
     * {@link ca.cegep.incidents.model.Incident}).
     */
    public int calculerDelaiCibleHeures(Priorite priorite, int heuresEcoulees) {
        int delai = 0;
        if (heuresEcoulees > 0) {
            if (priorite == Priorite.HAUTE) {
                delai = heuresEcoulees * 2;
                if (delai > 4) {
                    delai = 4;
                }
            } else if (priorite == Priorite.MOYENNE) {
                delai = heuresEcoulees * 1;
                if (delai > 24) {
                    delai = 24;
                }
            } else {
                delai = heuresEcoulees / 2;
                if (delai > 72) {
                    delai = 72;
                }
            }
        }
        return delai;
    }

    public List<ChangementStatut> historique(Long id) {
        trouver(id);
        return historiqueRepository.findByIncidentId(id);
    }

    private void enregistrerChangement(Long incidentId, Statut ancienStatut, Statut nouveauStatut) {
        if (ancienStatut != nouveauStatut) {
            historiqueRepository.enregistrer(
                    new ChangementStatut(incidentId, ancienStatut, nouveauStatut, LocalDateTime.now()));
        }
    }

    private void verifierNonFerme(Incident incident) {
        if (incident.getStatut() == Statut.FERME) {
            throw new IllegalStateException("Un incident fermé ne peut plus être modifié");
        }
    }
}

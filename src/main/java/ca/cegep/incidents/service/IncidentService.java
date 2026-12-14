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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.List;

/** Logique métier des incidents. */
@Service
public class IncidentService {

    private final IncidentRepository repository;
    private final PosteRepository posteRepository;
    private final HistoriqueStatutRepository historiqueRepository;
    private static final Logger LOGGER = LoggerFactory.getLogger(IncidentService.class);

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

    /** Assigne un technicien à un incident et met à jour son statut. */
    public Incident assignerTechnicien(Long id, String technicien) {
        Incident incident = trouver(id);
        verifierNonFerme(incident);
        verifierNomTechnicien(technicien);
        Statut ancienStatut = incident.getStatut();

        incident.setTechnicienAssigne(mettreEnFormeNom(technicien));
        incident.setStatut(statutApresAssignation(ancienStatut));
        LOGGER.info("Technicien {} assigné à l'incident #{}", incident.getTechnicienAssigne(), incident.getId());

        Incident sauvegarde = repository.save(incident);
        enregistrerChangement(sauvegarde.getId(), ancienStatut, sauvegarde.getStatut());
        return sauvegarde;
    }

    private void verifierNomTechnicien(String technicien) {
        if (technicien == null || technicien.isBlank()) {
            throw new IllegalArgumentException("Le nom du technicien est obligatoire");
        }
    }

    // "  jEAN " devient "Jean" : première lettre en majuscule, le reste en minuscules.
    private String mettreEnFormeNom(String technicien) {
        String nom = technicien.trim();
        return nom.substring(0, 1).toUpperCase() + nom.substring(1).toLowerCase();
    }

    // Un incident en cours reste en cours ; dans tous les autres cas, il devient assigné.
    private Statut statutApresAssignation(Statut statutActuel) {
        return statutActuel == Statut.EN_COURS ? Statut.EN_COURS : Statut.ASSIGNE;
    }
        
    /** Délai cible de résolution (en heures) : la règle est portée par chaque priorité. */
    public int calculerDelaiCibleHeures(Priorite priorite, int heuresEcoulees) {
        return priorite.calculerDelaiCibleHeures(heuresEcoulees);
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

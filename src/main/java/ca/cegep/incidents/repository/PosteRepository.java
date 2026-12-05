package ca.cegep.incidents.repository;

import ca.cegep.incidents.model.Poste;
import ca.cegep.incidents.model.EtatPoste;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Accès aux données : les postes sont gardés en mémoire (perdus à l'arrêt de l'application). */
@Repository
public class PosteRepository {

    private final Map<Long, Poste> postes = new LinkedHashMap<>();
    private long prochainId = 1;

    public PosteRepository() {
        save(new Poste(null, "Poste 1", EtatPoste.FONCTIONNEL, 1L));
        save(new Poste(null, "Poste 2", EtatPoste.FONCTIONNEL, 1L));
        save(new Poste(null, "Poste 3", EtatPoste.HORS_SERVICE, 1L));
        save(new Poste(null, "Poste 1", EtatPoste.FONCTIONNEL, 2L));
        save(new Poste(null, "Poste 2", EtatPoste.FONCTIONNEL, 2L));
        save(new Poste(null, "Poste 1", EtatPoste.FONCTIONNEL, 4L));
    }

    public List<Poste> findAll() {
        return new ArrayList<>(postes.values());
    }

    public List<Poste> findByLocalId(Long localId) {
        return postes.values().stream()
                .filter(poste -> poste.getLocalId().equals(localId))
                .collect(Collectors.toList());
    }

    public Optional<Poste> findById(Long id) {
        return Optional.ofNullable(postes.get(id));
    }

    public Poste save(Poste poste) {
        if (poste.getId() == null) {
            poste.setId(prochainId++);
        }
        postes.put(poste.getId(), poste);
        return poste;
    }

    public void deleteById(Long id) {
        postes.remove(id);
    }
}

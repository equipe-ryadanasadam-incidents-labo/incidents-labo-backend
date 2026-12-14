# incidents-labo-api — Backend

API REST de signalement et de suivi des incidents sur les postes informatiques des locaux du Cégep.

## Démarrer le projet

```bash
./mvnw spring-boot:run
```

L'API démarre sur `http://localhost:8080`. La documentation interactive Swagger est disponible à
`http://localhost:8080/swagger-ui.html`.

## Lancer les tests

```bash
./mvnw test
```

## Architecture (packages)

| Package | Rôle |
|---|---|
| `model` | Entités du domaine (`Local`, `Poste`, `Incident`) |
| `repository` | Accès aux données, en mémoire (`Map`), avec données d'exemple préchargées |
| `service` | Logique métier et règles de validation |
| `controller` | Points d'entrée REST (`@RestController`) |
| `exception` | Exceptions métier et gestion centralisée des erreurs (`@RestControllerAdvice`) |

## Points d'entrée (endpoints) principaux

| Méthode | URL | Description |
|---|---|---|
| GET | `/api/locaux` | Liste des locaux |
| GET | `/api/locaux/{id}` | Détail d'un local |
| GET | `/api/locaux/{id}/statistiques` | Statistiques des incidents d'un local |
| POST | `/api/locaux` | Créer un local |
| PUT | `/api/locaux/{id}` | Modifier un local |
| DELETE | `/api/locaux/{id}` | Supprimer un local |
| GET | `/api/postes?localId=` | Liste des postes (filtre optionnel par local) |
| GET | `/api/postes/{id}` | Détail d'un poste |
| POST | `/api/postes` | Créer un poste |
| PATCH | `/api/postes/{id}/etat` | Changer l'état d'un poste |
| DELETE | `/api/postes/{id}` | Supprimer un poste |
| GET | `/api/incidents` | Liste des incidents, avec filtres optionnels (voir plus bas) |
| GET | `/api/incidents/{id}` | Détail d'un incident |
| POST | `/api/incidents` | Signaler un incident |
| PUT | `/api/incidents/{id}` | Modifier un incident |
| PATCH | `/api/incidents/{id}/statut` | Changer le statut d'un incident |
| PATCH | `/api/incidents/{id}/assigner` | Assigner un technicien |
| DELETE | `/api/incidents/{id}` | Supprimer un incident |

## Fonctionnalités ajoutées

### Filtrage et recherche des incidents
`GET /api/incidents` accepte des paramètres facultatifs, combinables :

| Paramètre | Exemple | Effet |
|---|---|---|
| `localId` | `1` | Incidents des postes de ce local |
| `priorite` | `HAUTE` | `BASSE`, `MOYENNE` ou `HAUTE` |
| `statut` | `OUVERT` | `OUVERT`, `ASSIGNE`, `EN_COURS`, `RESOLU` ou `FERME` |
| `dateSignalementDebut` | `2026-12-01` | Signalés à partir de cette date |
| `dateSignalementFin` | `2026-12-31` | Signalés jusqu'à cette date |
| `texteRecherche` | `écran` | Description contenant ce texte (insensible à la casse) |

Sans paramètre, la route retourne tous les incidents. Une valeur invalide ou une date de début
postérieure à la date de fin retourne une erreur `400`.

### Statistiques par local
`GET /api/locaux/{id}/statistiques` retourne le nombre d'incidents, les incidents ouverts
(ni résolus ni fermés), le temps moyen de résolution en heures et le ou les postes les plus signalés
(tous les postes à égalité sont listés). La date de résolution (`dateResolution`) est enregistrée
automatiquement quand un incident passe au statut `RESOLU`. Un local inexistant retourne `404`.

## Code smells corrigés

| Smell | Où | Correction |
|---|---|---|
| *Long Method* | `IncidentService.assignerTechnicien` | Méthode découpée (`verifierNomTechnicien`, `mettreEnFormeNom`, `statutApresAssignation`) ; chaîne de `if/else` redondante remplacée par une seule condition ; `System.out.println` remplacé par un logger SLF4J |
| *Magic Numbers* et conditions répétées | `IncidentService.calculerDelaiCibleHeures` | Règles (multiplicateur, diviseur, plafond) nommées et portées par l'enum `Priorite`, écrites une seule fois |

## État du build

![Build](https://github.com/equipe-ryadanasadam-incidents-labo/incidents-labo-backend/actions/workflows/ci.yml/badge.svg)
## Modèle de données

Voir `ENONCE_PROJET.md` à la racine du projet pour le détail du modèle `Local` / `Poste` / `Incident`
et le backlog de fonctionnalités à implémenter.

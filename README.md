# incidents-labo-api — Backend

[![Build](https://github.com/equipe-ryadanasadam-incidents-labo/incidents-labo-backend/actions/workflows/ci.yml/badge.svg)](https://github.com/equipe-ryadanasadam-incidents-labo/incidents-labo-backend/actions/workflows/ci.yml)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=equipe-ryadanasadam-incidents-labo_incidents-labo-backend&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=equipe-ryadanasadam-incidents-labo_incidents-labo-backend)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=equipe-ryadanasadam-incidents-labo_incidents-labo-backend&metric=coverage)](https://sonarcloud.io/summary/new_code?id=equipe-ryadanasadam-incidents-labo_incidents-labo-backend)

API REST (Spring Boot, Java 21) de signalement et de suivi des incidents sur les postes informatiques des locaux du Cégep.

---

## Démarrer le projet

```bash
./mvnw spring-boot:run
```

L'API démarre sur `http://localhost:8080`. La documentation interactive Swagger est disponible à `http://localhost:8080/swagger-ui.html`.

## Lancer les tests et la couverture

```bash
./mvnw test
./mvnw verify   # Exécute les tests et génère le rapport JaCoCo dans target/site/jacoco/
```

---

## Architecture

### Packages Java

| Package | Rôle |
|---|---|
| `model` | Entités et enums du domaine (`Local`, `Poste`, `Incident`, `ChangementStatut`, `StatistiquesLocal`, `Priorite`, `Statut`, `EtatPoste`) |
| `repository` | Accès aux données en mémoire (`Map`), avec données d'exemple préchargées et historique des statuts |
| `service` | Logique métier, validation, recherche/filtrage, statistiques et export CSV |
| `controller` | Points d'entrée REST (`@RestController`) |
| `exception` | Exceptions métier (`RessourceIntrouvableException`) et gestion centralisée des erreurs (`@RestControllerAdvice`) |

### Architecture de déploiement (AKS)

```text
Navigateur ─► Ingress (ingress-nginx : incidents-ryadanasadam.canadacentral.cloudapp.azure.com)
                ├── /api, /swagger-ui*, /v3/api-docs ─► Service ClusterIP (:8080) ─► 2× Pods Backend (Spring Boot)
                │                                                                        ▲ ConfigMap + Secret
                └── / ────────────────────────────────► Service ClusterIP (:80)   ─► 2× Pods Frontend (Nginx + React PULSAR)
```

---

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
| GET | `/api/incidents/export` | Export CSV des incidents (avec les mêmes filtres optionnels) |
| GET | `/api/incidents/{id}` | Détail d'un incident |
| GET | `/api/incidents/{id}/historique` | Historique horodaté des changements de statut |
| POST | `/api/incidents` | Signaler un incident |
| PUT | `/api/incidents/{id}` | Modifier un incident |
| PATCH | `/api/incidents/{id}/statut` | Changer le statut d'un incident |
| PATCH | `/api/incidents/{id}/assigner` | Assigner un technicien |
| DELETE | `/api/incidents/{id}` | Supprimer un incident |

---

## Bogues corrigés

| Bogue | Où | Correction |
|---|---|---|
| Création/modification d'incident avec un `posteId` inexistant | `IncidentService.creer`, `IncidentService.modifier` | Validation systématique contre `PosteRepository` via `IncidentService.verifier(...)` (retourne `404 Not Found` si le poste est introuvable) |
| Modification d'un incident déjà `FERME` et transitions invalides | `IncidentService`, `Statut` | Vérification `verifierNonFerme(...)` (`409 Conflict`) et validation stricte des transitions via `Statut.peutPasserA(...)` (`OUVERT → ASSIGNE → EN_COURS → RESOLU → FERME`) |

## Code smells corrigés

| Smell | Où | Correction |
|---|---|---|
| *Primitive Obsession* | `Incident`, `Poste`, services et contrôleurs | Remplacement des `String` brutes par les enums typés `Priorite`, `Statut` et `EtatPoste` |
| Validation dupliquée | `IncidentService.creer`, `IncidentService.modifier` | Extraction d'une méthode partagée `IncidentService.verifier(...)` |
| *Long Method* | `IncidentService.assignerTechnicien` | Méthode découpée (`verifierNomTechnicien`, `mettreEnFormeNom`, `statutApresAssignation`) ; chaîne de `if/else` redondante remplacée ; `System.out.println` remplacé par un logger SLF4J sans donnée utilisateur dans les logs |
| *Magic Numbers* et conditions répétées | `IncidentService.calculerDelaiCibleHeures` | Règles (multiplicateur, diviseur, plafond) nommées et portées par l'enum `Priorite` |

---

## Fonctionnalités ajoutées

> **Justification SemVer (`MINOR`)** : les 4 fonctionnalités ci-dessous ajoutent de nouveaux endpoints et des paramètres de requête optionnels sans modifier ni casser les contrats existants de l'API.

### 1. Historique des changements de statut
- Chaque transition de statut (création initiale `null → OUVERT`, `changerStatut`, `assignerTechnicien`) est enregistrée avec son horodatage dans `HistoriqueStatutRepository`.
- Consultable via `GET /api/incidents/{id}/historique` (`404` si l'incident n'existe pas).

### 2. Filtrage et recherche des incidents
`GET /api/incidents` accepte des paramètres facultatifs, combinables (`IncidentRechercheService`) :

| Paramètre | Exemple | Effet |
|---|---|---|
| `localId` | `1` | Incidents des postes de ce local |
| `priorite` | `HAUTE` | `BASSE`, `MOYENNE` ou `HAUTE` |
| `statut` | `OUVERT` | `OUVERT`, `ASSIGNE`, `EN_COURS`, `RESOLU` ou `FERME` |
| `dateSignalementDebut` | `2026-12-01` | Signalés à partir de cette date |
| `dateSignalementFin` | `2026-12-31` | Signalés jusqu'à cette date |
| `texteRecherche` | `écran` | Description contenant ce texte (insensible à la casse) |

Sans paramètre, la route retourne tous les incidents. Une valeur invalide ou une date de début postérieure à la date de fin retourne `400`.

### 3. Statistiques par local
`GET /api/locaux/{id}/statistiques` (`StatistiqueLocalService`) retourne le nombre total d'incidents, le nombre d'incidents ouverts (ni résolus ni fermés), le temps moyen de résolution en heures et le ou les postes les plus signalés (tous les postes à égalité sont listés). La date de résolution (`dateResolution`) est enregistrée automatiquement quand un incident passe à `RESOLU`. Un local inexistant retourne `404`.

### 4. Export CSV des incidents
`GET /api/incidents/export` (`IncidentExportService`) génère un rapport CSV RFC 4180 (`text/csv; charset=UTF-8`, `Content-Disposition: attachment; filename="incidents.csv"`) contenant les colonnes `id,description,priorite,statut,local,poste,technicienAssigne,dateSignalement,dateResolution`, et accepte les mêmes filtres optionnels que `GET /api/incidents`.

---

## Pipeline CI/CD et Déploiement

### Pipeline CI/CD (`.github/workflows/ci.yml`)
1. **`build-test`** : compilation Maven, tests unitaires et contrôleurs, rapport de couverture **JaCoCo**, analyse statique **SonarCloud**.
2. **`docker`** (sur `push` / tag `v*.*.*`) : construction d'image multi-étapes (non-root `app`, `apk upgrade --no-cache`), scan de vulnérabilités **Trivy** (`CRITICAL,HIGH`, bloquant), publication multi-architecture (`linux/amd64`, `linux/arm64`) sur **GHCR** (`ghcr.io/equipe-ryadanasadam-incidents-labo/incidents-labo-backend`).
3. **`release`** (sur tag `v*.*.*`) : création automatique d'une GitHub Release.

### Déploiement Docker local
```bash
docker build -t incidents-labo-backend:local .
docker run --rm -p 8080:8080 incidents-labo-backend:local
```

### Déploiement Kubernetes / Helm sur AKS
Les manifestes bruts sont dans `k8s/` et le chart Helm complet (déployant le backend **et** le frontend derrière un Ingress NGINX) est dans `helm/incidents-labo/` :

```bash
# Créer et sélectionner le namespace dédié
kubectl create namespace incidents-labo
kubectl config set-context --current --namespace=incidents-labo

# Valider puis installer le chart Helm
helm lint ./helm/incidents-labo
helm install incidents-labo ./helm/incidents-labo -n incidents-labo

# Vérifier les pods, services et l'Ingress
kubectl get pods,svc,ingress -n incidents-labo

# Mise à jour sans interruption avec rollback automatique
helm upgrade incidents-labo ./helm/incidents-labo \
  --set backend.image.tag=v1.0.2 \
  --set frontend.image.tag=v1.0.2 \
  --atomic -n incidents-labo
```

- **Application en ligne (AKS)** : `http://incidents-ryadanasadam.canadacentral.cloudapp.azure.com`
- **API / Swagger** : `http://incidents-ryadanasadam.canadacentral.cloudapp.azure.com/swagger-ui.html`

## Modèle de données

Voir [ENONCE_PROJET.md](ENONCE_PROJET.md) pour le détail du modèle `Local` / `Poste` / `Incident` et des exigences du projet.

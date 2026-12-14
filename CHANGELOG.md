# Changelog

Toutes les modifications notables de `incidents-labo-backend` sont documentées dans ce fichier.
Ce projet suit le format [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/) et le versionnage sémantique [SemVer](https://semver.org/).

## [Non publié]

> **Justification SemVer (`MINOR`)** : ajout de l'export CSV (`GET /api/incidents/export`), réusinages internes sans changement cassant et mise à jour complète de la documentation.

### Ajouté
- **Export CSV des incidents** : `IncidentExportService`, endpoint `GET /api/incidents/export` (supportant tous les filtres existants) et tests associés (`IncidentExportServiceTest`, `IncidentControllerTest`).
- **Kubernetes & Helm** : manifestes complets (`k8s/`) et chart Helm (`helm/incidents-labo/`) déployant le backend et le frontend sur AKS avec `ConfigMap`, `Secret`, `ClusterIP` Services et `Ingress` NGINX.

### Modifié
- **Réusinage — *Long Method*** : `IncidentService.assignerTechnicien` découpée en méthodes dédiées (`verifierNomTechnicien`, `mettreEnFormeNom`, `statutApresAssignation`) ; la chaîne de `if/else` redondante sur `Statut` est remplacée par une seule condition.
- **Réusinage — *Magic Numbers* et conditions répétées** : les règles du délai cible (multiplicateur, diviseur, plafond) sont portées par l'enum `Priorite`.
- `System.out.println` remplacé par un logger SLF4J, sans donnée fournie par l'utilisateur dans les logs.
- Documentation complète dans `README.md` (architecture, endpoints, bogues/smells corrigés, fonctionnalités, CI/CD et déploiement AKS/Helm).

## [1.0.2] - 2026-12-11

> **Justification SemVer (`1.0.2` — PATCH)** : correctif de construction Docker multi-architecture (`linux/amd64` + `linux/arm64`) pour compatibilité avec les nœuds AKS ARM64, sans modification de l'API.

### Corrigé
- Publication multi-architecture (`linux/amd64`, `linux/arm64`) dans `.github/workflows/ci.yml` (via QEMU + Docker Buildx, `provenance: false`) et optimisation de l'étape de build dans `Dockerfile` (`--platform=$BUILDPLATFORM`).

## [1.0.1] - 2026-12-11

> **Justification SemVer (`1.0.1` — PATCH)** : correctif de sécurité uniquement, sans ajout de fonctionnalité ni changement cassant sur l'API.

### Sécurité
- Mise à jour de `spring-boot-starter-parent` de `4.1.0` vers `4.1.3` dans `pom.xml` afin de corriger les 18 vulnérabilités `CRITICAL`/`HIGH` détectées par Trivy dans `app.jar` (`spring-webmvc` `7.0.8` → `7.0.11`, `tomcat-embed-core` `11.0.22` → `11.0.27`, `com.fasterxml.jackson` `2.21.4` → `2.21.8`, `tools.jackson` `3.1.4` → `3.1.8`).

## [1.0.0] - 2026-12-11

> **Justification SemVer (`1.0.0`)** : première version de production stabilisée, intégrant la correction des bogues hérités, le réusinage des code smells, la couverture de tests, le pipeline CI/CD complet et les premières fonctionnalités du backlog.

### Ajouté
- **Historique des changements de statut** : conservation horodatée de chaque transition de statut et nouvel endpoint `GET /api/incidents/{id}/historique`.
- **Statistiques par local** : nouvel endpoint `GET /api/locaux/{id}/statistiques` (incidents ouverts, temps moyen de résolution, poste le plus signalé).
- **Filtrage et recherche d'incidents** : paramètres de requête optionnels sur `GET /api/incidents` (`localId`, `priorite`, `statut`, `dateSignalementDebut`, `dateSignalementFin`, `texteRecherche`).
- **Tests automatisés et couverture** : tests unitaires et contrôleurs (JUnit 5, Mockito, MockMvc) pour les services, dépôts, contrôleurs et enums, avec rapport de couverture **JaCoCo**.
- **Pipeline CI/CD indépendant** (`.github/workflows/ci.yml`) : build et tests Maven, rapport JaCoCo, analyse **SonarCloud**, image Docker multi-étapes, scan de vulnérabilités **Trivy**, publication sur **GHCR** et création automatique de **Release** sur tag `vX.Y.Z`.

### Modifié
- **Réusinage — *Primitive Obsession*** : remplacement des chaînes brutes (`String`) par les enums typés `Priorite`, `Statut` et `EtatPoste` dans les modèles, dépôts, services et contrôleurs.
- **Réusinage — Validation dupliquée** : extraction de la validation commune de création et modification d'incident dans `IncidentService.verifier(...)`.
- Passage de la version cible Java à Java 21 dans `pom.xml`.

### Corrigé
- Validation de l'existence de `posteId` contre `PosteRepository` lors de la création et de la modification d'un incident (renvoie `404 Not Found` si le poste n'existe pas).
- Protection des incidents au statut `FERME` contre toute modification, réassignation ou changement de statut (`409 Conflict`), et validation stricte des transitions de la machine à états (`OUVERT → ASSIGNE → EN_COURS → RESOLU → FERME`).
- Mise à jour des paquets Alpine (`apk upgrade --no-cache`) dans le `Dockerfile` pour corriger la vulnérabilité `CVE-2026-140044` (`busybox`) détectée par Trivy.

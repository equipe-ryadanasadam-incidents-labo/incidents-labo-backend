# Changelog

Toutes les modifications notables de `incidents-labo-backend` sont documentées dans ce fichier.
Ce projet suit le format [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/) et le versionnage sémantique [SemVer](https://semver.org/).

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
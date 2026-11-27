# Journal d'avancement — Les Délices du Pays

> Document simple et daté : ce qui a été fait, quand, et où le vérifier.
> Détail technique : [`Etat-du-projet.md`](Etat-du-projet.md) · Board : [`Jira-Board-DDP.md`](Jira-Board-DDP.md) · API : [`API-Reference.md`](API-Reference.md)

**Dernière mise à jour : 27 novembre 2026** · Branche de référence : `develop`

> Nouveau : **[Rapport d'intégration Front ↔ Back](Rapport-Integration-Front-Back.md)** — ce que le front doit faire, ce qui manque au back, plan en 3 tranches.

---

## 1. Qui a fait quoi

| Auteur (Git) | Volume | Périmètre |
|---|---:|---|
| `Parker` (Frange Parker dans Jira) | 22 commits | Entités et modèles, premiers services, gestion d'erreurs, champ `qrCodeUrl` |
| `nonochristelle12-crypto` | 46 commits | API REST, sécurité JWT, temps réel STOMP, tests, Docker, documentation |
| `Njoh` | 1 commit | Création du dépôt |

Le travail est vérifiable dans Git : `git shortlog -sne`.

---

## 2. Chronologie

| Date | Travaux effectués | Preuve |
|---|---|---|
| **13/11** | Création du dépôt | commit initial `477e40e` |
| **14 → 17/11** | Mise en place du socle Spring Boot et de la structure du projet | historique Git |
| **18/11** | Entités MongoDB, gestion d'erreurs centralisée (Parker) ; API commande client (DDP-17), transitions de statut (DDP-18), KDS (DDP-19) | `7712307`, `3d9eb88`, `61b03c1` |
| **19/11** | Reprise de la pile Docker, intégration des branches | `4157c11` → `70b86ed` |
| **20/11** | Revue et fusion des PR #9 à #13 (Parker) | `402d9da` → `ce3a759` |
| **22/11** | Complétion des services et API (auth, personnel, appels serveur, statistiques, propositions, tables, sessions) ; authentification STOMP ; delta de synchronisation du menu ; idempotence hors-ligne ; conformité CDC v4 ; Virtual Threads ; repli REST des notifications ; test de charge ; runbook LAN | `8599630`, `991b613`, `3bdfbc8`, `4ae30da`, `9f47303`, `c99d52a`, `2d4e00b`, `0c1dd47` |
| **22/11** | Recette conteneur complète : image `--no-cache`, smokes 8/8 et 5/5, contrôles 401/403/200, 3 conteneurs `healthy` | `docs/Etat-du-projet.md` §3.3 |
| **23/11** | Tombstones par suppression logique + couverture HTTP des contrôleurs ; revue du front Railway (PWA statique, non branchée) | `32b0739` |
| **25/11** | Javadoc des 51 endpoints (description + codes HTTP) ; inventaire `docs/API-Reference.md` + `docs/API-Endpoints.csv` ; récupération du board Jira (37 tickets) et analyse des écarts | `bcf2bcf`, `f0f9210` |
| **26/11** | Documentation OpenAPI 3 + Swagger UI (DDP-33) ; génération des QR codes de table en PNG (DDP-41) ; couverture HTTP complémentaire (DDP-35, 36, 37, 38, 39, 41) ; audit du front et recette front→back 19/19 ; ce journal | branches `feat/DDP-33-openapi-swagger`, `feat/DDP-41-qr-codes`, `test/couverture-http` |
| **27/11** | Rapport d'intégration Front ↔ Back : verdict, contrat d'API, checklist front en 3 tranches, manques back, décisions ouvertes | `docs/Rapport-Integration-Front-Back.md` |
| **27/11** | **Fusion des quatre branches sur `develop`** : OpenAPI/Swagger (DDP-33), QR codes PNG (DDP-41), couverture HTTP (DDP-35 à 39) et documentation. Conflits `OpenApiConfig`, `pom.xml`, `SecurityConfig` et test OpenAPI résolus ; **279 tests verts**. Documentation post-fusion (journal, état, rapport) | `755b37f`, `b9a5894`, `77049eb`, `9cff89d`, `60040dc` |

---

## 3. Où en est le projet au 27/11/2026

| Domaine | État | Vérification |
|---|---|---|
| Backend Spring Boot | **Livré, `develop` à jour** | **279 tests verts, 0 échec, 1 ignoré** (`VirtualThreadsTest`, JDK 17 local) |
| API REST | **52 endpoints** documentés | `docs/API-Reference.md`, `docs/API-Endpoints.csv` |
| Documentation interactive | **Livrée sur `develop`** | `/swagger-ui.html` et `/v3/api-docs` |
| QR codes des tables | **Livrés sur `develop`** | `GET /api/admin/tables/{id}/qr` (PNG) |
| Temps réel STOMP | **Livré** | smokes STOMP 5/5 |
| Stack Docker | **Opérationnelle, image du 23/11** | 3 conteneurs `healthy`, `/actuator/health` → `UP` ; rebuild nécessaire pour embarquer les fusions |
| Frontend React PWA | **Dépôt reçu, 100 % mocké** | `github.com/HAVN237/Delices_du_pays_frontend` : build OK, mais **aucun appel API** (`fetch`/`axios` absents) |
| Intégration front ↔ back | **Non commencée** | l'API répond au parcours (recette 19/19), le front ne l'appelle pas encore |

---

## 4. Travaux du 26/11 — désormais fusionnés (27/11)

| Branche | Contenu | Commit d'origine | État |
|---|---|---|---|
| `feat/DDP-33-openapi-swagger` | Documentation OpenAPI 3 + Swagger UI, 2 tests | `52d1874` | **Fusionnée** dans `develop` (`755b37f`) |
| `feat/DDP-41-qr-codes` | QR codes PNG, 7 tests, inventaire à 52 endpoints | `809e7ab` | **Fusionnée** dans `develop` (`b9a5894`) |
| `test/couverture-http` | 16 tests HTTP/STOMP : DDP-35, 36, 37, 38, 39 | `f7d3f14` | **Fusionnée** dans `develop` (`77049eb`) |
| `docs/journal-avancement` | Ce document + état du projet + rapport | `397a02b` | **Fusionnée** dans `develop` (`9cff89d`) |

**Résolution des conflits** : `OpenApiConfig` conserve l'implémentation de `develop` (`ErrorResponse`, `staffJwt`, `clientSession`) enrichie de la description et du contact de DDP-33 ; `pom.xml` garde springdoc 3.0.3 **et** zxing 3.5.4 sans doublon ; `SecurityConfig` n'a plus qu'une série de matchers Swagger ; `OpenApiDocumentationTest` vérifie les schémas réellement exposés.

---

## 5. Ce qui reste à faire

| Priorité | Tâche | Responsable |
|---|---|---|
| ~~Haute~~ | ~~Fusionner les 4 branches dans `develop`~~ — **fait le 27/11** | Équipe backend |
| Haute | Reconstruire l'image Docker du backend (`docker compose up -d --build backend`) | Backend |
| Haute | Intégrer le front à l'API : client HTTP, menu, session QR, commande, suivi, connexion du personnel | Backend + front |
| Haute | Autoriser l'origine front (CORS + WebSocket) et brancher l'API | Backend + front |
| Haute | Parcours complet : session → menu → commande → KDS → notification | Équipe |
| Moyenne | Mettre à jour Jira : `DDP-34` → `DDP-40` en Terminé, `DDP-33` et `DDP-41` à fermer après fusion | Chef de projet |
| Moyenne | Créer les tickets Jira manquants (`DDP-42`+) : tombstones, tests HTTP, conformité CDC v4, repli REST, Virtual Threads | Chef de projet |
| Basse | HTTPS, DNS local, sauvegardes, QR imprimés, onduleur (Sprint 4) | Terrain |
| Basse | Merge `develop` → `main` et tag de version | Équipe |

---

## 6. Espace de travail local (27/11/2026)

Un dossier de travail commun a été créé pour la suite, avec les deux dépôts côte à côte :

```
C:\Users\KAM-COMPUTER\Documents\Projet par défaut\havn\
├── Delices_du_pays_backend\    (branche develop, commit ef90803)
└── Delices_du_pays_frontend\   (branche main, commit 3fafc48)
```

- **Backend** : clone de `https://github.com/HAVN237/Delices_du_pays_backend.git` sur `develop`, à jour des quatre fusions (279 tests verts).
- **Frontend** : clone de `https://github.com/HAVN237/Delices_du_pays_frontend.git` sur `main`. Le dépôt a avancé de **8 commits** depuis l'audit du 26/11 (découpage de `appController`, plan de salle, encaissements, KDS, suivi multi-commandes) mais reste **100 % mocké** : toujours aucun `fetch`/`axios`/`VITE_API_URL`.
- Les anciens clones (à la racine de `Projet par défaut`) restent en place et intacts ; le dossier `havn` est le nouvel espace de référence pour l'intégration.

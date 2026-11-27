# Board Jira DDP — état réel au 25/11/2026

> **Source** : `https://havn237.atlassian.net/jira/software/projects/DDP/boards/1`
> **Compte connecté** : ATEKOUMBO EXCEL (`atekoumboexcell@gmail.com`)
> **Extraction** : API REST Jira v3, `project = DDP ORDER BY key ASC`
> **Volume** : **37 tickets** — clés `DDP-4` à `DDP-41`
> **Export Excel** : `docs/Jira-Board-DDP.csv` (séparateur `;`, UTF-8)

---

## 1. Synthèse

| Statut Jira | Catégorie | Nombre |
|---|---|---:|
| A faire | À faire | 26 |
| terminer | Terminé | 6 |
| en cour | En cours | 4 |
| Building | En cours | 1 |
| **Total** | | **37** |

> **Relevé du 26/11** : depuis l'export du 25/11, `DDP-34` et `DDP-40` ont été assignés à ATEKOUMBO EXCEL et passés en « en cour ».
> Les deux lignes correspondantes du tableau complet et du CSV ont été mises à jour.

| Type | Nombre |
|---|---:|
| Epic | 4 |
| Story | 23 |
| Tâche | 9 |
| Subtask | 1 |

| Sprint | Tickets |
|---|---:|
| Sprint 1 — Socle Docker + API REST | 6 |
| Sprint 2 — Interfaces UI | 13 |
| Sprint 3 — Offline + WebSockets | 2 |
| Sprint 4 — Déploiement terrain | 5 |
| Sprint 5 — Back-office + Railway | 3 |
| Sprint 6 — Synchronisation local ↔ Railway | 1 |
| Sprint 7 — Précommande à distance | 1 |
| Sprint 8 — Module À Emporter | 1 |
| Sans sprint (épics + sous-tâche) | 5 |

**Épics** : `DDP-5` Infrastructure, `DDP-6` API & Données, `DDP-7` Frontend PWA, `DDP-8` Hébergement/Synchronisation.
**Anomalies** : `DDP-32` absente du board ; `DDP-1` à `DDP-3` absentes ; `DDP-4` (« Sous-tâche 2.1 ») est orpheline (aucun parent).

---

## 2. Écart entre Jira et le code réellement livré

Le backend est en avance sur le board : **7 tâches marquées « A faire » sont déjà implémentées et testées** (254 tests verts, recette conteneur du 22/11).

| Ticket Jira | Contenu | Preuve dans le dépôt | Statut Jira | Action recommandée |
|---|---|---|---|---|
| `DDP-34` | API Session client (QR code) | `ClientSessionController`, `ClientSessionServiceImpl`, 4 tests | en cour | → **Terminé** |
| `DDP-35` | Suivi + annulation commande client | `OrderController` (GET client, cancel), 14 tests `OrderControllerTest` | A faire | → **Terminé** |
| `DDP-36` | Authentification du personnel | `AuthController`, `AuthServiceImpl`, `JwtService`, 9 tests | A faire | → **Terminé** |
| `DDP-37` | Temps réel WebSocket | `WebSocketConfig`, `StompAuthChannelInterceptor`, smokes STOMP | A faire | → **Terminé** |
| `DDP-38` | API Personnel : modification, annulation, sessions | `OrderController`, `StaffOrderController`, `StaffSessionController` | A faire | → **Terminé** |
| `DDP-39` | Appels serveur / bip | `ServerCallController`, `ServerCallServiceImpl`, 7 tests | A faire | → **Terminé** |
| `DDP-40` | API Notifications | `ClientNotificationController`, `StaffNotificationController`, repli REST | en cour | → **Terminé** |
| `DDP-41` | API Admin : tables et QR codes | CRUD tables livré (`TableController`) ; **QR codes non livrés** | A faire | → **Partiel** (créer un ticket QR) |
| `DDP-33` | Documentation OpenAPI (Swagger) | **Non installé** — Javadoc complète + `docs/API-Reference.md` seulement | en cour | Rester ouvert |
| `DDP-9`, `DDP-15` → `DDP-19` | Socle Docker, entités, menu, commandes, statuts, KDS | Livrés, 254 tests | terminer | Cohérent ✔ |
| `DDP-10` → `DDP-14` | HTTPS, DNS MikroTik, sauvegardes, QR, onduleur | Non faits (hors dépôt) ; `scripts/backup-mongo.ps1` existe partiellement | A faire | Cohérent |
| `DDP-21` | Interface Client PWA | Maquette Railway statique (pas d'appels API) | Building | Cohérent, à poursuivre |
| `DDP-25` | Interface Serveur | Non branchée | en cour | Cohérent |
| `DDP-22` → `DDP-27` | Suivi, PWA offline, KDS, admin | Non livrés | A faire | Cohérent |
| `DDP-28` → `DDP-31` | Railway, sync, précommande, à emporter | Phases futures | A faire | Cohérent |

---

## 3. Alerte critique : deux numérotations DDP incompatibles

Les documents locaux (`docs/Sprint3-Backlog.md`, `docs/Sprint3-Jira-Import.csv`) utilisent **les mêmes clés `DDP-31` à `DDP-53` pour d'autres sujets** que Jira. Exemples :

| Clé | Signification dans **Jira** | Signification dans les **docs locaux** |
|---|---|---|
| `DDP-31` | US-23 — Module À Emporter | Backend — Socle STOMP |
| `DDP-33` | US-24 — Documentation OpenAPI | Backend — Notification client |
| `DDP-41` | US-32 — API Admin tables/QR | Backend — Idempotence hors-ligne |
| `DDP-49` → `DDP-53` | **n'existent pas** (max = DDP-41) | Conformité CDC v4, Virtual Threads, repli REST, tombstones, tests HTTP |

**Conséquence** : un ticket « DDP-31 » cité en réunion ne désigne pas le même travail selon la source.

**Décision recommandée**
1. **Jira devient la source unique** de vérité pour les clés.
2. Ne plus réutiliser `DDP-31` → `DDP-41` dans les documents locaux ; les requalifier par leur intitulé Jira.
3. Créer dans Jira les travaux non tracés (tombstones, tests HTTP, conformité v4, repli REST, Virtual Threads) avec des clés **`DDP-42` et suivantes**.
4. Supprimer ou rattacher `DDP-4` (sous-tâche orpheline).

---

## 4. Tableau complet

| Clé | Type | Résumé | Statut | Assigné | Priorité | Épic | Sprint | Points |
|---|---|---|---|---|---|---|---|---|
| DDP-4 | Subtask | Sous-tâche 2.1 | A faire |  |  |  |  |  |
| DDP-5 | Epic | EPIC 1 — Socle Technique & Infrastructure | A faire |  | High |  |  |  |
| DDP-6 | Epic | EPIC 2 — API & Données (Backend Spring Boot) | A faire |  | High |  |  |  |
| DDP-7 | Epic | EPIC 3 — Frontend PWA (React + Offline + WebSockets) | A faire |  | High |  |  |  |
| DDP-8 | Epic | EPIC 4 — Hébergement en ligne & Synchronisation (Phases 2–4) | A faire |  | Medium |  |  |  |
| DDP-9 | Story | US-01 — Docker Compose : 3 conteneurs (Spring Boot + MongoDB + Nginx) | terminer | ATEKOUMBO EXCEL | High | DDP-5 | Sprint 1 — Socle Docker + API REST | 5 |
| DDP-10 | Story | US-02 — HTTPS Let's Encrypt + configuration Nginx (PWA + API + WebSockets) | A faire |  | High | DDP-5 | Sprint 4 — Déploiement terrain | 5 |
| DDP-11 | Story | US-03 — DNS local MikroTik : résolution du domaine sans internet | A faire |  | High | DDP-5 | Sprint 4 — Déploiement terrain | 2 |
| DDP-12 | Story | US-04 — Sauvegardes MongoDB nocturnes + copie hors site + test de restauration | A faire |  | High | DDP-5 | Sprint 4 — Déploiement terrain | 3 |
| DDP-13 | Story | US-05 — QR codes par table (génération + plastification + tests multi-téléphones) | A faire |  | Medium | DDP-5 | Sprint 4 — Déploiement terrain | 2 |
| DDP-14 | Story | US-06 — Test d'autonomie onduleur (≥ 20 min, Mini-PC + routeur) | A faire |  | Medium | DDP-5 | Sprint 4 — Déploiement terrain | 1 |
| DDP-15 | Story | US-07 — Entités Java + schéma MongoDB (Plat, Categorie, Table, Commande, LigneCommande) | terminer | Frange Parker | High | DDP-6 | Sprint 1 — Socle Docker + API REST | 8 |
| DDP-16 | Story | US-08 — API Menu public (GET catégories + plats, sans authentification) | terminer | ATEKOUMBO EXCEL | High | DDP-6 | Sprint 1 — Socle Docker + API REST | 5 |
| DDP-17 | Story | US-09 — API Commande client (POST /commandes, cycle de vie, idempotence) | terminer | ATEKOUMBO EXCEL | High | DDP-6 | Sprint 1 — Socle Docker + API REST | 5 |
| DDP-18 | Story | US-10 — API Transitions de statut (PATCH /commandes/{id}/statut, serveur + cuisinier) | terminer | ATEKOUMBO EXCEL | High | DDP-6 | Sprint 1 — Socle Docker + API REST | 3 |
| DDP-19 | Story | US-11 — API KDS (file d'attente cuisine, FIFO, notification serveur à la fin) | terminer | ATEKOUMBO EXCEL | High | DDP-6 | Sprint 1 — Socle Docker + API REST | 3 |
| DDP-20 | Story | US-12 — Back-Office Admin (CRUD carte + tableau de bord du jour) | A faire |  | Medium | DDP-6 | Sprint 5 — Back-office + Railway | 5 |
| DDP-21 | Story | US-13 — Interface Client PWA (sélection table, menu, panier, confirmation) | Building | oco solutech | High | DDP-7 | Sprint 2 — Interfaces UI | 8 |
| DDP-22 | Story | US-14 — Suivi commande en temps réel (WebSocket STOMP, reconnexion automatique) | A faire |  | High | DDP-7 | Sprint 2 — Interfaces UI | 5 |
| DDP-23 | Story | US-15 — PWA installable (manifest, Service Worker, stratégies de cache) | A faire |  | High | DDP-7 | Sprint 3 — Offline + WebSockets | 5 |
| DDP-24 | Story | US-16 — Mode offline (file d'attente IndexedDB, retry automatique, idempotence) | A faire |  | High | DDP-7 | Sprint 3 — Offline + WebSockets | 5 |
| DDP-25 | Story | US-17 — Interface Serveur (alerte sonore, validation/rejet commande, tablette) | en cour | oco solutech | High | DDP-7 | Sprint 2 — Interfaces UI | 5 |
| DDP-26 | Story | US-18 — Interface KDS Cuisine (file FIFO, tickets détaillés, bouton Terminé) | A faire |  | High | DDP-7 | Sprint 2 — Interfaces UI | 5 |
| DDP-27 | Story | US-19 — Interface Admin Back-Office (gestion carte + tableau de bord) | A faire |  | Medium | DDP-7 | Sprint 5 — Back-office + Railway | 5 |
| DDP-28 | Story | US-20 — Déploiement Railway (HTTPS auto, CORS, WebSockets, sauvegardes en ligne) | A faire |  | Medium | DDP-8 | Sprint 5 — Back-office + Railway | 5 |
| DDP-29 | Story | US-21 — Synchronisation bidirectionnelle local ↔ Railway (file d'attente, conflits, propriétaire) | A faire |  | Medium | DDP-8 | Sprint 6 — Synchronisation local ↔ Railway | 8 |
| DDP-30 | Story | US-22 — Précommande à distance (validation stock en temps réel, notification client) | A faire |  | Low | DDP-8 | Sprint 7 — Précommande à distance | 13 |
| DDP-31 | Story | US-23 — Module À Emporter (numéro de retrait, KDS distinctif, notification prête) | A faire |  | Low | DDP-8 | Sprint 8 — Module À Emporter | 8 |
| DDP-33 | Tâche | US-24 — Documentation OpenAPI de l'API (Swagger) | en cour | Frange Parker | Highest | DDP-6 | Sprint 2 — Interfaces UI |  |
| DDP-34 | Tâche | US-25 - API Session client (ouverture par QR code) | en cour | ATEKOUMBO EXCEL | High | DDP-6 | Sprint 2 - Interfaces UI |  |
| DDP-35 | Tâche | US-26 — API Suivi et annulation de commande (client) | A faire |  | High | DDP-6 | Sprint 2 — Interfaces UI |  |
| DDP-36 | Tâche | US-27 — Authentification du personnel (service + API de connexion) | A faire |  | High | DDP-6 | Sprint 2 — Interfaces UI |  |
| DDP-37 | Tâche | US-28 — Temps réel WebSocket | A faire |  | Medium | DDP-6 | Sprint 2 — Interfaces UI |  |
| DDP-38 | Tâche | US-29 — API Personnel : modification et annulation de commande, sessions de table | A faire |  | High | DDP-6 | Sprint 2 — Interfaces UI |  |
| DDP-39 | Tâche | US-30 — Appels serveur / bip (service + API) | A faire |  | Medium | DDP-6 | Sprint 2 — Interfaces UI |  |
| DDP-40 | Tâche | US-31 - API Notifications (consultation et lecture) | en cour | ATEKOUMBO EXCEL | Medium | DDP-6 | Sprint 2 - Interfaces UI |  |
| DDP-41 | Tâche | US-32 — API Admin : tables et QR codes | A faire |  | Medium | DDP-6 | Sprint 2 — Interfaces UI |  |

---

## 5. Actions proposées — non exécutées

Aucune modification n'a été faite dans Jira. Pour aligner le board sur la réalité :

1. **Passer en Terminé** : `DDP-34`, `DDP-35`, `DDP-36`, `DDP-37`, `DDP-38`, `DDP-39`, `DDP-40`.
2. **Laisser ouvert** : `DDP-33` (OpenAPI non installé), `DDP-41` (QR codes manquants).
3. **Créer les tickets manquants** avec des clés `DDP-42`+ : tombstones, couverture HTTP, conformité CDC v4, repli REST, Virtual Threads.
4. **Nettoyer** `DDP-4` (sous-tâche orpheline) et vérifier l'absence de `DDP-32`.
5. **Assigner** les tickets frontend (`DDP-21`, `DDP-22`, `DDP-23`, `DDP-24`, `DDP-26`) à l'équipe front.

> Pour appliquer ces changements, une confirmation explicite est nécessaire : les transitions Jira ont un effet réel sur le board de l'équipe.


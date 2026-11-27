# État du projet — Les Délices du Pays

> **Dernière mise à jour** : 26 novembre 2026
> **Branche de référence** : `develop` — HEAD `f0f9210` (+ 3 branches en attente de fusion)
> **Périmètre de ce dépôt** : backend Spring Boot + stack Docker. Le frontend React PWA vit dans un dépôt séparé (pas encore publié).

---

## 1. Résumé en une minute

| Domaine | Statut | Preuve |
|---|---|---|
| Backend Spring Boot | **Livré, `develop` à jour** | 279 tests verts (0 échec, 1 ignoré), recette conteneur du 22/11, poussé sur `origin/develop` |
| Stack Docker (backend + MongoDB + nginx) | **Opérationnelle (image du 23/11)** | 3 conteneurs `healthy`, `http://localhost/actuator/health` → `UP` ; rebuild à faire pour embarquer les fusions |
| Frontend React PWA | **Dépôt reçu le 26/11, 100 % mocké** | `github.com/HAVN237/Delices_du_pays_frontend` : build OK, mais aucun appel API (`fetch`/`axios` absents) |
| Suivi Jira (board DDP) | **Récupéré le 25/11** | 37 tickets `DDP-4` → `DDP-41` ; 7 tickets en retard sur le code |
| Livraisons du 26/11 | **Fusionnées dans `develop` le 27/11** | OpenAPI/Swagger (DDP-33), QR codes PNG (DDP-41), 16 tests (DDP-35 à 39) et recette front→back 19/19 |
| Intégration front ↔ back | **Non commencée** | CORS validé (5173), API prête, mais le front n'appelle encore aucune route |
| Démonstration | **Partielle** | Backend seul (menu public, Postman, smokes) ; le front doit encore être branché à l'API |

**Message clé** : le backend est prêt et testé ; le front est versionné mais encore 100 % mocké, l'intégration API reste à faire.

---

## 2. Périmètre

**Inclus dans ce dépôt**
- API REST (menu, sessions client, commandes, staff, admin, statistiques).
- Temps réel STOMP/WebSocket (KDS, staff, client) avec authentification.
- Sécurité JWT, rôles, sessions de table.
- Persistance MongoDB, tombstones (suppression logique), delta de synchronisation.
- Conteneurisation et documentation d'exploitation.

**Explicitement hors périmètre**
- Frontend React PWA (décision d'équipe : développement séparé).
- Déploiement public du backend : cible = Mini-PC en LAN, derrière nginx.

---

## 3. Backend — livré

### 3.1 Fonctionnalités couvertes

| Domaine | Contenu livré |
|---|---|
| Menu | Catégories, plats, options ; publication ; tombstones ; `GET /api/menu` et delta `/api/menu/sync?since=` |
| Session client | Ouverture et authentification d'une table (`/api/client/session/*`) |
| Commandes | Création idempotente (`clientRequestId`), lecture, annulation, transitions de statut |
| KDS | File de préparation, détails, présence, transitions `/api/staff/orders/{id}/status` |
| Notifications | Client et staff, temps réel + **repli REST** (`/api/client/notifications`, `/api/staff/notifications`) |
| Appels serveur | Bouton « Appeler serveur », acquittement staff |
| Administration | Personnel, tables, statistiques, propositions de menu |
| Sécurité | JWT, résolution des rôles, auth STOMP, routes publiques/protégées |
| Offline | Idempotence des commandes, delta de synchronisation |

### 3.2 Qualité et tests

**35 classes de test, 279 tests sur `develop`**, répartis ainsi :

| Paquet | Classes | Tests | Couverture |
|---|---:|---:|---|
| `controller` | 15 | 131 | Endpoints HTTP via MockMvc (200/201/204/400/401/403/404/409) |
| `service` | 10 | 91 | Règles métier, tombstones, transitions, notifications, QR codes |
| `security` | 3 | 32 | JWT, rôles, authentification STOMP |
| `backend` | 3 | 10 | Contexte Spring, transitions, 7 tests d'intégration MongoDB |
| `exception` | 1 | 9 | Gestionnaire d'erreurs global |
| `config` | 3 | 6 | WebSocket, Virtual Threads, documentation OpenAPI |

**Dernière exécution : 27/11/2026** (après fusion des quatre branches)

```
Tests run: 279, Failures: 0, Errors: 0, Skipped: 1
BUILD SUCCESS
```

- 1 test ignoré **volontairement** : `VirtualThreadsTest`, désactivé sur JVM 17 (`@EnabledForJreRange(min = JAVA_21)`), exécuté dans l'image Java 21.
- Les quatre branches du 26/11 (DDP-33, DDP-41, `test/couverture-http`, `docs/journal-avancement`) sont fusionnées : le total est passé de 254 à **279 tests**.
- Commande : `.\mvnw.cmd -B -o "-Dmaven.compiler.release=17" test`.
- Rapports : `target/surefire-reports/`.

### 3.3 Recette conteneur (22/11/2026)

| Contrôle | Résultat |
|---|---|
| Build image `--no-cache` | OK |
| `smoke-sprint3.mjs` | 8/8 |
| `smoke-stomp-auth.mjs` (mode sûr) | 5/5 |
| Contrôles HTTP sécurité | 401 / 403 / 200 / 200 / 401 / 403 conformes |
| Repli REST notifications | `ORDER_PREPARING` reçu puis `read=true` |
| Tombstone catégorie + plat | Vérifié de bout en bout |
| Conteneurs | backend, mongodb, nginx `healthy` |

### 3.4 Documentation de l'API

| Élément | Valeur |
|---|---|
| Endpoints recensés | **52** sur 16 contrôleurs |
| Commentés en Javadoc | **52 / 52** (description + codes HTTP) |
| Accès | ADMIN 15, STAFF 19, CLIENT 9, PUBLIC 9 |
| Référence lisible | `docs/API-Reference.md` |
| Version Excel | `docs/API-Endpoints.csv` (séparateur `;`, UTF-8 BOM) |
| Régénération | `powershell -ExecutionPolicy Bypass -File scripts\export-api-endpoints.ps1` |
| OpenAPI / Swagger | **`develop`** : `/swagger-ui.html` + `/v3/api-docs` (fusionné le 27/11) |

### 3.5 État Git

| Indicateur | Valeur |
|---|---|
| Branche | `develop` = `origin/develop` (0 avance / 0 retard) |
| Working tree | propre, aucun stash |
| HEAD | `60040dc` — 27/11/2026 (test OpenAPI aligné après fusion) |
| Branches en attente | aucune : les 4 branches du 26/11 sont fusionnées |
| Avance sur `main` | 63 commits, 197 fichiers, +16 013 / −1 |
| Branches | 15 branches locales, **toutes fusionnées** dans `develop` |
| Tags | aucun |

**Point d'attention** : `main` est resté au commit initial. Si une revue passe par `main`, elle ne verra pas le travail. Un merge `develop` → `main` ou un tag de version reste à décider.

---

## 4. Suivi Jira — board DDP au 25/11/2026

> Board : `https://havn237.atlassian.net/jira/software/projects/DDP/boards/1`
> Extraction via l'API REST Jira v3 (`project = DDP ORDER BY key ASC`), compte ATEKOUMBO EXCEL.
> Détail complet : `docs/Jira-Board-DDP.md` — export Excel : `docs/Jira-Board-DDP.csv`.

### 4.1 Contenu du board

**37 tickets**, clés `DDP-4` → `DDP-41`.

| Statut | Tickets |
|---|---:|
| A faire | 26 |
| terminer | 6 |
| en cour | 4 |
| Building | 1 |

| Type | Tickets |
|---|---:|
| Epic | 4 |
| Story | 23 |
| Tâche | 9 |
| Subtask | 1 |

**Épics** : `DDP-5` Infrastructure, `DDP-6` API & Données, `DDP-7` Frontend PWA, `DDP-8` Hébergement/Synchronisation.
**Anomalies** : `DDP-32` absente ; `DDP-1` à `DDP-3` absentes ; `DDP-4` (« Sous-tâche 2.1 ») orpheline.

### 4.2 Écart entre le board et le code livré

Le backend est **en avance sur Jira** : 7 tâches encore « A faire » sont implémentées et testées (279 tests verts, recette conteneur du 22/11).

| Ticket | Contenu | Réalité dans le dépôt | Statut Jira | Action proposée |
|---|---|---|---|---|
| `DDP-34` | API session client (QR) | `ClientSessionController` + service + tests | A faire | → Terminé |
| `DDP-35` | Suivi / annulation commande client | `OrderController` (routes client) | A faire | → Terminé |
| `DDP-36` | Authentification du personnel | `AuthController`, JWT, 9 tests | A faire | → Terminé |
| `DDP-37` | Temps réel WebSocket | `WebSocketConfig`, auth STOMP, smokes | A faire | → Terminé |
| `DDP-38` | API personnel : commandes, sessions | `StaffOrderController`, `StaffSessionController` | A faire | → Terminé |
| `DDP-39` | Appels serveur / bip | `ServerCallController` + 7 tests | A faire | → Terminé |
| `DDP-40` | API notifications | `ClientNotificationController`, `StaffNotificationController` | A faire | → Terminé |
| `DDP-41` | API admin tables + QR codes | CRUD livré ; QR codes **générés en PNG** (`GET /api/admin/tables/{id}/qr`, fusionné dans `develop`) | A faire | → Terminé |
| `DDP-33` | Documentation OpenAPI | **Livrée sur la branche `feat/DDP-33-openapi-swagger`** (`/swagger-ui.html`, `/v3/api-docs`) | en cour | → Terminé après fusion |

Le reste du board est cohérent : `DDP-9` et `DDP-15` → `DDP-19` (Sprint 1 backend) sont bien terminés ; les tickets frontend (`DDP-21` → `DDP-27`) et terrain (`DDP-10` → `DDP-14`) restent ouverts.

### 4.3 Alerte : deux numérotations DDP incompatibles

Les documents locaux (`docs/Sprint3-Backlog.md`, `docs/Sprint3-Jira-Import.csv`) réutilisent les clés `DDP-31` → `DDP-53` **pour d'autres sujets** que Jira :

| Clé | Sens dans Jira | Sens dans les docs locaux |
|---|---|---|
| `DDP-31` | US-23 — Module À Emporter | Backend — Socle STOMP |
| `DDP-33` | US-24 — Documentation OpenAPI | Backend — Notification client |
| `DDP-41` | US-32 — API Admin tables/QR | Backend — Idempotence hors-ligne |
| `DDP-49` → `DDP-53` | **n'existent pas** | Conformité CDC v4, Virtual Threads, repli REST, tombstones, tests HTTP |

**Décision** : Jira devient la source unique des clés. Les travaux non tracés (tombstones, couverture HTTP, conformité CDC v4, repli REST, Virtual Threads) devront être créés en `DDP-42` et suivantes.

> Aucune modification n'a été appliquée dans Jira : les transitions engagent le board de l'équipe et attendent une validation explicite.

---

## 5. Frontend — état constaté le 27/11/2026

Dépôt : `https://github.com/HAVN237/Delices_du_pays_frontend` — branche `main`, commit **`3fafc48`** au 27/11 (l'audit initial portait sur `404678a`), **non modifié**.

**Nouveautés depuis l'audit (8 commits, 26 → 27/11)**
- Découpage de `appController.js` en contrôleurs spécialisés.
- Espace service : plan de salle, appels, commandes et encaissements en file d'attente, gestion de plusieurs commandes par table.
- Espace cuisine : KDS (`KdsView`, `KdsTicket`), suivi multi-commandes et notifications push, logo sur l'accueil.

**Ce qui fonctionne**
- `npm ci` puis `npm run build` : build PWA réussi (25 entrées précachées).
- `npm run lint` : 0 erreur (avertissements uniquement dans `dev-dist/`, artefact généré).
- Interface en français, identité visuelle soignée, parcours visible : choix de table → carte → panier → suivi.

**Ce qui manque pour l'intégration**
- **Aucun appel à l'API** : toujours 0 occurrence de `fetch`, `axios` ou `VITE_API_URL` dans `src/` au 27/11. `AGENTS.md` confirme « Pas de serveur/API : le backend est mocké ».
- **17 plats en dur** dans `src/models/platModel.js` (le backend en sert 15 avec des UUID).
- **Commande simulée** (`CMD-xxx`) dans `commandeModel.js`, **PIN locaux** `1234/2345/3456` dans `personnelModel.js`.
- **Aucun routeur** : la route `/t/{numéro}` encodée dans les QR codes n'existe pas côté front.
- Icônes de manifest : vérifier la présence réelle des PNG 192/512.

**Conclusion** : le front progresse vite sur les écrans (service, cuisine, encaissements), mais reste **100 % mocké**. L'intégration API n'a pas commencé.

➡️ Détail complet, checklist et plan : **[`Rapport-Integration-Front-Back.md`](Rapport-Integration-Front-Back.md)**.

---

## 6. Intégration front ↔ back — plan

### 6.1 Prérequis

| Prérequis | Détail |
|---|---|
| Dépôt front | **Reçu** : `github.com/HAVN237/Delices_du_pays_frontend`, branche `main` (`404678a`) |
| URL d'API | Variable côté front `VITE_API_URL` (à créer) |
| CORS backend | `APP_CORS_ALLOWED_ORIGINS=https://<domaine-front>` (valeurs par défaut : `localhost:5173` et `localhost:3000`, déjà validées) |
| WebSocket | Même liste d'origines que le CORS |
| HTTPS | Un front Railway (HTTPS) ne peut pas appeler `http://localhost` : tester avec le front en local, ou exposer le backend via tunnel HTTPS |
| Client HTTP | À créer côté front (`apiClient.js`) : aucun appel réseau n'existe aujourd'hui |

### 6.2 Endpoints utiles au parcours client

| Étape | Endpoint |
|---|---|
| Ouvrir / authentifier une table | `POST /api/client/session/open`, `GET /api/client/session/authenticate` |
| Charger la carte | `GET /api/menu`, `GET /api/menu/sync?since=…` |
| Commander | `POST /api/client/orders` (avec `clientRequestId`) |
| Suivre | `GET /api/client/orders`, `GET /api/client/orders/{id}` |
| Annuler | `POST /api/client/orders/{id}/cancel` |
| Appeler le serveur | `POST /api/client/calls` |
| Notifications | `GET /api/client/notifications`, `PATCH /api/client/notifications/{id}/read` |
| Côté staff | `GET /api/staff/orders`, `PATCH /api/staff/orders/{id}/status`, WebSocket `/kds` |

Détails des payloads : `README.md` (aide-mémoire API) et `postman/Delices-du-Pays-Sprint1.postman_collection.json`.

### 6.3 Étapes et critères d'acceptation

1. Brancher le client HTTP du front (`VITE_API_URL`, `apiClient.js`).
2. Vérifier l'origine front (CORS + WebSocket) — déjà OK pour `localhost:5173`.
3. Brancher session, menu, commande, suivi, notifications (voir le plan en 3 tranches du rapport).
4. **Critère** : commande passée depuis le front → visible sur le KDS → statut mis à jour → notification reçue côté client.
5. Geler la version : commit, tag éventuel, données de démo figées.

---

## 7. Risques et parades

| Risque | Impact | Parade |
|---|---|---|
| Front livré tardivement | Pas de test de bout en bout | Le front est reçu et audité ; l'intégration est découpée en 3 tranches (voir `Rapport-Integration-Front-Back.md`) ; démo backend seule possible en attendant |
| Origine Railway refusée | Toutes les requêtes front en échec | Ajouter `APP_CORS_ALLOWED_ORIGINS` avant le test |
| Contenu mixte HTTPS → HTTP | Appels bloqués par le navigateur | Front en local (`npm run dev`) ou tunnel HTTPS |
| Données de démo polluées par les tests | Statistiques faussées en soutenance | `APP_FIXTURES_RESET=true` puis remettre à `false` **avant** la démo |
| JVM locale 17 vs cible 21 | 1 test ignoré en local | `-Dmaven.compiler.release=17` ; le test tourne dans l'image Java 21 |

---

## 8. Journal daté

| Date | Avancement |
|---|---|
| 16 → 19/11 | Sprint 1 : socle Spring Boot, MongoDB, Docker, premières routes |
| 22/11 | Conformité CDC v4 (notifications, alerte immédiate, numéro de table, temps moyen) ; Virtual Threads ; repli REST notifications |
| 22 → 23/11 | Tombstones (DDP-52) ; 85 tests HTTP sur 12 contrôleurs (DDP-53) ; documentation ; recette conteneur complète |
| 23/11 | Revue du front Railway : PWA statique, non branchée ; décision d'attendre le dépôt front |
| 24 → 25/11 | Aucune modification de code métier ; vérification de la suite le 25/11 : 254 tests verts, stack saine |
| 25/11 | Rédaction du présent état d'avancement |
| 25/11 (soir) | Javadoc complétée sur les 51 endpoints (codes HTTP) ; inventaire `docs/API-Reference.md` + CSV Excel généré par script |
| 25/11 (nuit) | Récupération du board Jira DDP (37 tickets) via l'API REST ; export `docs/Jira-Board-DDP.csv` et analyse `docs/Jira-Board-DDP.md` ; 7 tickets identifiés en retard sur le code |
| 26/11 | DDP-33 : documentation OpenAPI 3 + Swagger UI (2 tests) — branche `feat/DDP-33-openapi-swagger` |
| 26/11 | DDP-41 : QR codes de table en PNG, `GET /api/admin/tables/{id}/qr` (6 tests) — branche `feat/DDP-41-qr-codes` |
| 26/11 | Journal d'avancement daté `docs/Journal-Avancement.md` — branche `docs/journal-avancement` |
| 26/11 | Couverture HTTP/STOMP complémentaire : DDP-35 (détail + annulation client), DDP-36 (login sans mot de passe, ancien mot de passe), DDP-37 (isolation croisée staff/client), DDP-38 (paiement/reset), DDP-39 (appels), DDP-41 (QR 404) — branche `test/couverture-http`, **270 tests** |
| 26/11 | Audit du front `Delices_du_pays_frontend` : build OK, mais 0 appel API (données et commandes simulées). Recette front→back `scripts/smoke-front-back.mjs` : **19/19** (CORS 5173, menu, session, commande, suivi, transitions serveur/cuisinier, annulation) |
| 27/11 | **Fusion des 4 branches sur `develop`** : DDP-33 (`755b37f`), DDP-41 (`b9a5894`), couverture HTTP (`77049eb`), documentation (`9cff89d`). Conflits `OpenApiConfig`, `pom.xml`, `SecurityConfig`, test OpenAPI résolus ; **279 tests verts** (`60040dc`) |
| 27/11 | Rapport d'intégration front ↔ back `docs/Rapport-Integration-Front-Back.md` : verdict, contrat d'API, plan en 3 tranches, manques back, décisions ouvertes |

---

## 9. Reste à faire

- [x] **Fusionner les 4 branches du 26/11** : fait le 27/11 (`755b37f`, `b9a5894`, `77049eb`, `9cff89d`), 279 tests verts.
- [ ] Reconstruire l'image Docker du backend pour embarquer les fusions (`docker compose up -d --build backend`).
- [ ] Intégrer le front à l'API : client HTTP, menu, session QR, commande, suivi, connexion du personnel.
- [ ] Renseigner l'URL d'API côté front (`VITE_API_URL`).
- [ ] Vérifier le CORS et les WebSockets avec l'origine réelle du front (déjà OK pour `localhost:5173`).
- [ ] **Back** : servir les photos de plats (`/images/dishes/*.jpg` → 404 aujourd'hui).
- [ ] **Back** : exposer un endpoint public des tables (`GET /api/public/tables`).
- [ ] **Back** : ajouter `cancellable` dans `OrderResponse` et `dishName`/`lineTotal` dans `OrderItemResponse`.
- [ ] **Front** : créer `apiClient.js`, le routeur `/t/{numéro}` et remplacer les modèles mockés (3 tranches du rapport).
- [ ] Test de bout en bout : session → menu → commande → KDS → notification.
- [ ] Décider du merge `develop` → `main` et/ou d'un tag de version.
- [ ] Optionnel : réinitialiser les fixtures avant la démonstration.
- [ ] Optionnel : icônes PNG 192/512 + `apple-touch-icon` côté front.
- [ ] Mettre à jour le fichier Excel d'équipe (chemin à fournir) à partir de `docs/API-Endpoints.csv`.
- [ ] **Jira** (sur validation explicite) : passer `DDP-34` → `DDP-40` en Terminé ; `DDP-33` et `DDP-41` après fusion des branches.
- [ ] **Jira** : créer `DDP-42`+ pour les travaux non tracés (tombstones, tests HTTP, conformité CDC v4, repli REST, Virtual Threads).
- [ ] **Jira** : rattacher ou supprimer `DDP-4` (sous-tâche orpheline) et vérifier l'absence de `DDP-32`.

---

## 10. Commandes de vérification

```powershell
# Tests backend (JDK 17 local)
.\mvnw.cmd -B -o "-Dmaven.compiler.release=17" test

# Santé de la stack
docker compose ps
Invoke-RestMethod http://localhost/actuator/health

# Recettes bout en bout (stack démarrée)
node scripts/smoke-sprint3.mjs
node scripts/smoke-stomp-auth.mjs   # mode sûr : APP_SECURITY_ENABLED=true
node scripts/smoke-front-back.mjs   # parcours attendu par la PWA : 19 vérifications
```

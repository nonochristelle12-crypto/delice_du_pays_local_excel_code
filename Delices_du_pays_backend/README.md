# Delices_du_pays_backend

> Projet « Les Délices du Pays » — PWA restauration, Douala (Cameroun)
> Socle technique Sprint 1 : **Java 21 / Spring Boot 4 + MongoDB**, déploiement offline-first sur Mini-PC local.

## Docker Compose — DDP-9 (Sprint 1)

Stack **3 conteneurs** orchestrée par `docker-compose.yml` :

| Service | Image / build | Rôle | Port |
|---|---|---|---|
| `mongodb` | `mongo:7.0` | Base de données (volume `ldp_mongo_data`) | 27017 |
| `backend` | build `.` (contexte racine) | API Spring Boot (DDP-15 → DDP-19) | 8080 |
| `nginx` | `nginx:alpine` | Reverse proxy + PWA statique | 80 |

### Lancer

```bash
cp .env.example .env          # puis adapter le mot de passe et les ports si besoin
docker compose up -d --build
docker compose ps
```

Les noms de conteneurs sont générés par Compose (`<projet>-mongodb-1`, etc.) : deux clones ou deux branches peuvent coexister sans conflit de nom. Les ports hôte sont configurables via `MONGO_PORT`, `BACKEND_PORT` et `HTTP_PORT`.

### Démarrage sur une autre machine — dépannage

| Symptôme | Cause probable | Solution |
|---|---|---|
| `port is already allocated` | 80, 8080 ou 27017 déjà utilisés | Changer `HTTP_PORT`, `BACKEND_PORT` ou `MONGO_PORT` dans `.env` |
| `Authentication failed` | Volume MongoDB créé avec un autre mot de passe | `docker compose down -v` puis relancer (efface les données) |
| Backend en `unhealthy` | MongoDB pas encore prêt / URI incorrecte | `docker compose logs mongodb backend` ; vérifier `MONGO_DATABASE` |
| Nginx répond `502` au premier démarrage | Backend encore en cours de démarrage | Attendre le healthcheck (`docker compose ps`) |
| Build très long | Premier téléchargement Maven | Normal ; les builds suivants utilisent le cache BuildKit |

Le `Dockerfile` utilise l'image Maven officielle (aucun `mvnw` local requis) et un cache BuildKit pour `.m2`.

### Vérifier

```bash
docker compose logs -f backend
```

- Page d'accueil : http://localhost
- Santé de l'API : http://localhost/api/health → `{"status":"UP"}`
- Actuator : http://localhost:8080/actuator/health → `{"status":"UP"}`

### Arrêter

```bash
docker compose down           # garde les données MongoDB
docker compose down -v        # supprime aussi le volume MongoDB
```

### Sauvegarde MongoDB (avant réinstallation/migration)

```powershell
powershell -ExecutionPolicy Bypass -File scripts\backup-mongo.ps1
```

```bash
sh scripts/backup-mongo.sh
```

Restauration :

```bash
docker compose cp <dump> mongodb:/tmp/backup
docker compose exec -T mongodb mongorestore --username "$MONGO_INITDB_ROOT_USERNAME" --password "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin /tmp/backup
```

## Structure

```
.
├── docker-compose.yml    # orchestration des 3 services (build backend = racine)
├── Dockerfile            # build maven → runtime JRE 21
├── .dockerignore
├── .env.example          # modèle des variables (ne pas commiter .env)
├── pom.xml               # projet Maven à la racine (Spring Boot 4.0.9)
├── src/                  # code Java (package com.lesdelicesdupays.backend)
│   └── main/java/com/lesdelicesdupays/backend/
│       ├── controller/       # REST controllers (HealthController : /api/health)
│       ├── model/            # Entités MongoDB (DDP-15)
│       ├── dto/              # DTOs (DDP-15)
│       ├── repository/       # Repositories Spring Data MongoDB (DDP-15)
│       ├── service/          # Services métier (DDP-15)
│       └── exception/        # Gestion centralisée des erreurs
├── nginx/
│   ├── default.conf      # /api -> backend:8080, /kds -> WebSocket backend, / -> statique
│   └── html/index.html   # page de test PWA
└── scripts/backup-mongo.ps1
```

## Convention de branches & Jira

- Branche principale d'intégration : **`develop`**
- Branches fonctionnelles : `<int>/<JIRA-ID>` (ex : `backend_int_docker/DDP-9`, `feat/DDP-15-entites-mongodb`)
- Le ticket Jira est synchronisé automatiquement si la clé (ex : `DDP-9`) figure dans le nom de branche et dans le message de commit.

## Sprint 1 (16 → 19 nov 2026)

| Ticket | Tâche | Statut |
|---|---|---|
| DDP-9 | Docker Compose (3 conteneurs) | fusionné dans `develop` |
| DDP-15 | Entités Java + schéma MongoDB | fusionné dans `develop` |
| DDP-16 | API Menu public (GET catégories + plats) | fusionné dans `develop` |
| DDP-17 | API Commande client (POST) | fusionné dans `develop` |
| DDP-18 | API Transitions de statut (PATCH) | fusionné dans `develop` |
| DDP-19 | API KDS — file d'attente cuisine | fusionné dans `develop` |
| Audit | Services + API REST (auth, personnel, appels, stats, propositions) | fusionné dans `develop` (PR #14) |

Les endpoints DDP-16 → DDP-19 se branchent dans `src/main/java/com/lesdelicesdupays/backend/` — aucune modification du `Dockerfile` ou du `docker-compose.yml` n'est nécessaire.

### Variables d'environnement (`.env`)

`.env.example` liste toutes les variables. Les valeurs par défaut de `docker-compose.yml` suffisent pour une démonstration locale.

| Variable | Défaut | Rôle |
|---|---|---|
| `MONGO_ROOT_USER` / `MONGO_ROOT_PASSWORD` | `admin` / `lesdelices2026` | Compte root MongoDB (volume neuf uniquement) |
| `MONGO_DATABASE` | `delices_du_pays` | Base utilisée par le backend **et** `MONGO_INITDB_DATABASE` |
| `JWT_SECRET` | secret de dev | Signature des jetons (32 caractères min.) |
| `APP_SECURITY_ENABLED` | `false` | `true` = règles d'accès par rôle actives |
| `APP_CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Frontends autorisés |
| `APP_FRONTEND_BASE_URL` | `http://localhost:5173` | Base des QR codes de table |
| `APP_FIXTURES_ENABLED` | `true` | Charge le jeu de démonstration au démarrage |
| `APP_FIXTURES_RESET` | `false` | `true` = vide les collections avant rechargement |

> ⚠️ **Sécurité avant déploiement Mini-PC** : changer `JWT_SECRET` et `MONGO_ROOT_PASSWORD`, passer `APP_SECURITY_ENABLED=true`, et restreindre `APP_CORS_ALLOWED_ORIGINS` à l'adresse réelle du frontend. Le mot de passe de démonstration `Delices2026!` doit être réinitialisé pour tous les comptes.

## API REST — aide-mémoire

> Inventaire exhaustif (51 endpoints : méthode, chemin, accès, codes HTTP) : `docs/API-Reference.md`.
> Version Excel : `docs/API-Endpoints.csv`, régénérée par `scripts/export-api-endpoints.ps1`.

### Documentation interactive (OpenAPI / Swagger UI)

La documentation est générée depuis le code et servie par l'application :

| Adresse | Contenu |
|---|---|
| `http://localhost/swagger-ui.html` | Interface Swagger UI (essayer les routes depuis le navigateur) |
| `http://localhost/v3/api-docs` | Document OpenAPI 3 au format JSON |

- Accès **libre en lecture** (aucune donnée métier exposée) : les deux chemins sont ouverts même avec `APP_SECURITY_ENABLED=true`.
- Le schéma de sécurité `bearerAuth` permet de coller un JWT obtenu via `POST /api/auth/login` puis d'appeler les routes staff/admin.
- Les routes client utilisent le jeton de session (`Authorization: Bearer <jeton>`), indiqué dans chaque description.
- Dépendance : `springdoc-openapi-starter-webmvc-ui` 3.0.3 (alignée sur Spring Boot 4.0.x).

### Menu (public)
- `GET /api/menu` — menu publié complet
- `GET /api/menu/categories` — catégories publiées
- `GET /api/menu/dishes?categoryId=...` — plats publiés (filtre facultatif)
- `GET /api/menu/sync` — tout le menu publié pour le cache hors-ligne
- `GET /api/menu/sync?since=2026-11-22T20:00:00Z` — delta depuis cette date (+ listes `removed*`)

### Session client (publique, jeton de session)
- `POST /api/client/session/open` `{ "tableNumber": 1 }` → renvoie `{ "token": "..." }`
- `GET  /api/client/session/authenticate?token=...`
- `POST /api/client/orders` (en-tête `Authorization: Bearer <jeton>`) — passer commande
- `GET  /api/client/orders` / `GET /api/client/orders/{id}` / `POST /api/client/orders/{id}/cancel`
- `POST /api/client/calls` (en-tête `Authorization: Bearer <jeton>`) — appeler le serveur
- `GET  /api/client/notifications?since=...&limit=50` — repli REST des notifications (jeton de session)
- `PATCH /api/client/notifications/{id}/read` — marquer une notification comme lue

### Personnel (JWT, ou en-tête `X-Staff-Role` en développement)
- `POST /api/auth/login` `{ "email": "...", "password": "..." }` → JWT
- `GET  /api/auth/me`, `POST /api/auth/change-password`, `POST /api/auth/logout`
- `GET  /api/staff/orders?status=...`, `GET /api/staff/orders/{id}`, `GET /api/staff/orders/{id}/presence`
- `PUT  /api/staff/orders/{id}` — modification (serveur)
- `PATCH /api/staff/orders/{id}/status` — transition de statut
- `PATCH /api/staff/orders/{id}/items/{itemId}/cancel` — annulation de ligne (cuisinier)
- `GET  /api/staff/kds/orders?status=SENT_TO_KITCHEN` — file cuisine
- `GET  /api/staff/calls` / `PATCH /api/staff/calls/{id}/acknowledge` — appels serveur
- `GET  /api/staff/sessions` / `POST /api/staff/sessions/{id}/payment` / `.../reset`
- `POST /api/staff/menu-proposals` / `GET /api/staff/menu-proposals` — propositions (cuisinier)
- `GET  /api/staff/notifications?since=...&limit=50` — repli REST des notifications du personnel
- `GET  /api/staff/notifications/unread-count` — pastille des non-lues
- `PATCH /api/staff/notifications/{id}/read` — marquer une notification comme lue

### Admin (JWT ADMIN, ou `X-Staff-Role: ADMIN` en développement)
- `GET/POST/PUT /api/admin/staff`, `POST /api/admin/staff/{id}/reset-password`
- `GET/POST/PUT/DELETE /api/admin/tables`
- `GET /api/admin/tables/{id}/qr?size=320` — image **PNG** du QR code de la table (à imprimer / plastifier)
- `GET /api/admin/statistics?from=...&to=...` (ISO-8601, période ≤ 1 an)
- `GET /api/admin/menu-proposals` / `POST /api/admin/menu-proposals/{id}/review`

### Temps réel KDS (STOMP/SockJS)
- Endpoint : `/kds` — s'abonner à `/topic/kds/orders/cook` ou `/topic/kds/orders/server`
- Notifications : `/topic/staff/{userId}` (employé) et `/topic/client/session/{sessionId}` (client)
- Si `APP_SECURITY_ENABLED=true`, la trame `CONNECT` doit porter `Authorization: Bearer <JWT ou jeton de session>`
  et chaque `SUBSCRIBE` est vérifié (sa propre destination uniquement, KDS réservé à `COOK`/`SERVER`).
  Validé par `node scripts/smoke-stomp-auth.mjs`.

### Comptes et jetons de démonstration (`app.fixtures.enabled=true`)
- Comptes : `admin@`, `serveur1@`, `serveur2@`, `cuisinier1@`, `cuisinier2@` `lesdelicesdupays.cm` — mot de passe `Delices2026!`
- Jetons de session : `demo-table-1-a`, `demo-table-1-b`, `demo-table-2`, `demo-table-3`
- Identifiants stables : admin `...-0008-000000000001`, serveur1 `...-0008-000000000002`, cuisinier1 `...-0008-000000000004`

## Tests

```powershell
# Stack MongoDB démarrée (docker compose up -d mongodb), puis :
.\mvnw.cmd -B -o "-Dmaven.compiler.release=17" test
# → toute la suite doit être verte (0 échec)
#   1 test Virtual Threads est ignoré sur une JVM locale 17 ; il s'exécute sur l'image Java 21
#   Le décompte à jour est tenu dans docs/Etat-du-projet.md
```

Les tests d'intégration utilisent la base `delices_du_pays_test` (jamais la base de développement) avec
les identifiants par défaut du `docker-compose.yml`. Pour une autre instance MongoDB :

```powershell
$env:TEST_MONGODB_URI='mongodb://user:pass@localhost:27017/delices_du_pays_test?authSource=admin'
```

## Recette et déploiement
- `node scripts/smoke-sprint3.mjs` — fonctionnel (santé, sync menu, session, idempotence, notifications)
- `node scripts/smoke-stomp-auth.mjs` — sécurité STOMP, à lancer avec `APP_SECURITY_ENABLED=true`
- `node scripts/load-test-orders.mjs [--count=20] [--interval=6000]` — charge, aucune commande perdue
- `docs/Etat-du-projet.md` - état d'avancement daté, périmètre, tests et plan d'intégration front
- `docs/Journal-Avancement.md` - journal simple et daté : qui a fait quoi, quand, où le vérifier
- `docs/API-Reference.md` - inventaire des endpoints (méthode, chemin, accès, codes HTTP)
- `docs/API-Endpoints.csv` - même inventaire au format Excel (séparateur `;`)
- `docs/Jira-Board-DDP.md` - état réel du board Jira (37 tickets), écarts avec le code et actions proposées
- `docs/Jira-Board-DDP.csv` - export Excel du board DDP
- `docs/Runbook-Deploiement-LAN.md` - installation Mini-PC, PWA, sauvegardes et dépannage
- `docs/Sprint3-Backlog.md` / `docs/Sprint3-Jira-Import.csv` - **archive** locale, clés incompatibles avec Jira (voir `docs/Jira-Board-DDP.md` §3)

> **Source unique des clés de tickets** : Jira `DDP` — `https://havn237.atlassian.net/jira/software/projects/DDP/boards/1`.

> ⚠️ Le monorepo contient le projet Spring Boot à la **racine** (structure héritée de DDP-15). Toute la stack Docker est adaptée à cette disposition.

# AGENTS.md — Delices_du_pays_backend

API du projet « Délices du Pays ». **Spring Boot 4.0.9**, Java 21, MongoDB 7,
Maven. Ce fichier complète le guide racine `../AGENTS.md` et
`../docs/ETAT-ACTUEL.md` (état réel vs simulé).

## Commandes

```bash
# Pile backend seule (MongoDB + API + nginx)
docker compose up -d --build

# Tests
./mvnw test                 # Windows : .\mvnw.cmd test
# 279/279 avec un MongoDB joignable (voir ../docs/GUIDE-TESTS.md) ;
# sans base : 267 verts + 12 tests de contexte en échec.

# Compilation
./mvnw -B -DskipTests package
```

- API : http://localhost:8080
- Santé : http://localhost:8080/actuator/health
- Swagger : http://localhost:8080/swagger-ui.html

## Architecture

```
controller/  endpoints REST
service/     interfaces + implementation/
repository/  Spring Data MongoDB
model/       documents
dto/         request/ et response/
mapper/      entité ↔ DTO
exception/   ApiException, GlobalExceptionHandler
security/    JWT, rôles, CORS, STOMP
config/      Mongo, OpenAPI, WebSocket, scheduling
seeder/      fixtures
```

Une évolution suit toujours : **contrôleur → service → repository**, avec DTO
et mapper ; jamais d'entité exposée directement.

## Conventions d'API

- Erreur standard : `ErrorResponse { timestamp, status, code, message, path, details }`.
- Codes stables dans `ErrorCode` ; le front s'appuie sur `status` + `code`.
- Règles d'accès : `/api/client/**` public (session validée par le contrôleur),
  `/api/staff/**` rôles `SERVER`/`COOK`, `/api/admin/**` `ADMIN`.
- Un seul appel serveur `PENDING` par session client → `409` au second appel ;
  acquittement déjà fait → `409`.
- `ServerCallResponse` expose `tableNumber` (ajouté pour l'affichage service).

## Pièges

- **CORS** : le backend refuse une `Origin` inconnue (`403`). Les proxies Vite
  et nginx retirent l'en-tête (`proxy_set_header Origin "";`). Sinon, ajouter
  l'origine à `APP_CORS_ALLOWED_ORIGINS`.
- **Tests de contexte** : ils démarrent l'application et exigent MongoDB
  (`TEST_MONGODB_URI`).
- **Fixtures** : `APP_FIXTURES_ENABLED=true` et `APP_FIXTURES_RESET=true` pour
  réinitialiser les données de démonstration (local uniquement).
- **STOMP** : le broker publie `/topic/staff/{userId}`,
  `/topic/client/session/{sessionId}`, `/topic/kds/orders/cook|server`. Le front
  ne s'y abonne pas encore : ne pas supposer le temps réel côté client.
- `docs/Etat-du-projet.md`, `docs/Journal-Avancement.md` et
  `docs/Rapport-Integration-Front-Back.md` sont **historiques** (audit d'avant
  intégration).

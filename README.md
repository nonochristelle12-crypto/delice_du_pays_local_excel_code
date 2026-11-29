# Délices du Pays — application complète

[![CI](https://github.com/nonochristelle12-crypto/delice_du_pays_local_excel_code/actions/workflows/ci.yml/badge.svg)](https://github.com/nonochristelle12-crypto/delice_du_pays_local_excel_code/actions/workflows/ci.yml)

Application de restaurant : le client scanne le QR de sa table, commande depuis
son téléphone et suit sa commande ; le personnel retrouve les commandes et les
appels serveur en salle.

```
.
├── Delices_du_pays_backend/    API Spring Boot 4 (Java 21) + MongoDB
├── Delices_du_pays_frontend/   React 19 + Vite 8 + PWA
├── docker-compose.yml          pile complète (MongoDB + API + front nginx)
└── .env.example                variables de la pile Docker
```

Le backend et le frontend sont **tous les deux conteneurisés**
(`Delices_du_pays_backend/Dockerfile`, `Delices_du_pays_frontend/Dockerfile`)
et construits par le `docker-compose.yml` racine.

## Documentation

| Fichier | Contenu |
|---|---|
| [`AGENTS.md`](AGENTS.md) | point d'entrée pour reprendre le projet (règles, réel/simulé, tests) |
| [`docs/ETAT-ACTUEL.md`](docs/ETAT-ACTUEL.md) | travail effectué, décisions, limites, prochaines étapes |
| [`docs/GUIDE-DEMARRAGE.md`](docs/GUIDE-DEMARRAGE.md) | lancer en Docker ou en dev, comptes, dépannage |
| [`docs/GUIDE-DEVELOPPEMENT.md`](docs/GUIDE-DEVELOPPEMENT.md) | ajouter un écran ou un endpoint, conventions |
| [`docs/GUIDE-TESTS.md`](docs/GUIDE-TESTS.md) | tests backend, build front, recette manuelle |

## Démarrage rapide (Docker)

Prérequis : Docker Desktop avec Docker Compose.

```bash
cp .env.example .env          # facultatif : les défauts suffisent en local
docker compose up -d --build
```

| Service | URL |
|---|---|
| Application (client + personnel) | http://localhost:8081 |
| Table 3 (QR) | http://localhost:8081/t/3 |
| API | http://localhost:8080 |
| MongoDB | localhost:27017 |

Le front et l'API partagent la même origine : nginx sert le PWA et relaie
`/api` et `/kds` vers le conteneur `backend`. Aucun réglage CORS n'est donc
nécessaire, y compris depuis un téléphone sur le réseau local.

Pour changer les ports : `FRONTEND_PORT=80 docker compose up -d --build`.
Sur un poste où la pile du dossier backend tourne déjà, arrêter d'abord
l'ancienne pile (`docker compose down` dans `Delices_du_pays_backend`) pour
libérer 8080 et 27017.

### Données de démonstration
Le jeu de données (tables 1–9, carte, comptes) est optionnel :

```bash
APP_FIXTURES_ENABLED=true APP_FIXTURES_RESET=true docker compose up -d
```

Comptes du personnel : `serveur1@lesdelicesdupays.cm` /
`cuisinier1@lesdelicesdupays.cm`, mot de passe `Delices2026!`.

## Développement local (sans Docker pour le front)

```bash
# Terminal 1 — backend + MongoDB
cd Delices_du_pays_backend
docker compose up -d

# Terminal 2 — front
cd Delices_du_pays_frontend
npm ci
npm run dev        # http://localhost:5173
```

Vite relaie `/api` et `/kds` vers `http://localhost:8080` (voir
`vite.config.js`). `VITE_API_URL` reste **vide** : les appels sont relatifs.
Depuis un téléphone : `npm run dev -- --host`, puis
`http://<IP-du-PC>:5173/t/3`.

## Ce qui est réellement branché

- **Session client** : QR `/t/{numéro}` → `POST /api/client/session/open`,
  reprise au rechargement via `GET /api/client/session/authenticate` (jamais
  rouverte). Jeton opaque en `sessionStorage`.
- **Carte** : `GET /api/menu` (repli local si l'API est indisponible).
- **Commandes** : `POST /api/client/orders`, total recalculé côté serveur,
  suivi par polling 5 s, annulation `POST .../{id}/cancel` (refus `409` géré).
- **Appels serveur** : `POST /api/client/calls` côté client ;
  `GET /api/staff/calls` + `PATCH .../{id}/acknowledge` côté personnel, avec
  rafraîchissement toutes les 5 s (pas besoin de recharger la page).
- **Personnel** : `POST /api/auth/login` (JWT en `sessionStorage`).

Encore simulés : plan de salle, commandes/encaissements de l'espace service,
KDS, et le temps réel STOMP (`/topic/...`) — le suivi et les appels utilisent
le polling en attendant.

## Comportement des appels serveur

- Un seul appel `PENDING` par **session client** : un second appel renvoie
  `409` et le front affiche « Le serveur a déjà été appelé… ».
- Chaque ouverture de `/t/{n}` crée une nouvelle session : plusieurs sessions
  d'une même table peuvent donc avoir chacune un appel en attente. Le fil du
  service les affiche séparément, du plus ancien au plus récent.
- Un acquittement déjà effectué renvoie `409` : le front retire l'appel de la
  liste et affiche « appel déjà traité ».

## Notes de déploiement

- nginx **retire l'en-tête `Origin`** avant de relayer vers l'API : le backend
  applique sa propre liste CORS et répond `403` pour une origine inconnue
  (IP locale, tunnel). En cas de reverse proxy devant le front, faire de même
  ou ajouter l'origine à `APP_CORS_ALLOWED_ORIGINS`.
- Remplacer `JWT_SECRET` et les mots de passe MongoDB dans `.env`.
- `APP_FRONTEND_BASE_URL` doit pointer vers l'URL publique : elle sert à
  générer les QR codes des tables.
- Le service worker met `/api` et `/kds` en `NetworkOnly` (jamais de cache sur
  les données).

## Vérifications

```bash
cd Delices_du_pays_frontend && npm run build && npm run lint
cd ../Delices_du_pays_backend && ./mvnw test
```

Les tests unitaires passent sans base de données. En revanche, les tests de
contexte (`BackendApplicationTests`, `RepositoryIntegrationTests`,
`OpenApiDocumentationTest`, `VirtualThreadsTest`) démarrent l'application et
ont besoin d'un MongoDB joignable — sinon ces 12 tests échouent alors que les
267 autres passent. Avec la pile Docker lancée (port 27017 publié) :

```bash
docker run --rm \
  -e TEST_MONGODB_URI="mongodb://admin:lesdelices2026@host.docker.internal:27017/delices_du_pays_test?authSource=admin" \
  -v "$PWD:/app" -v ldp_m2_test:/root/.m2 -w /app \
  maven:3.9-eclipse-temurin-21 mvn -B test
```

Sous Linux, ajouter `--add-host=host.docker.internal:host-gateway`. Les tests
écrivent dans `delices_du_pays_test`, une base séparée : les données de
l'application ne sont pas touchées. Résultat attendu : **279 tests, 0 échec**.

Parcours à contrôler après un changement : `/t/3` → session → commande avec
option → suivi `PENDING` → annulation → rechargement (session reprise) →
appel serveur → apparition immédiate dans l'espace service (compte serveur) →
« Marquer comme vu » → changement de table.

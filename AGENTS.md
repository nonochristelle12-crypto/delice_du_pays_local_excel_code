# AGENTS.md — Délices du Pays (dépôt complet)

Point d'entrée pour toute personne ou IA qui reprend le projet.
Dernière mise à jour : 27/11/2026.

## 1. Contenu du dépôt

| Dossier | Rôle | Stack |
|---|---|---|
| `Delices_du_pays_backend/` | API REST + notifications STOMP | Spring Boot 4.0.9, Java 21, MongoDB 7, Maven |
| `Delices_du_pays_frontend/` | PWA client + espace personnel | React 19, Vite 8, Workbox, Oxlint (JavaScript) |
| `docker-compose.yml` | Pile complète | MongoDB + API + front nginx |

Les **deux services sont conteneurisés** :

- front : `Delices_du_pays_frontend/Dockerfile` (Node 22 → nginx 1.27) ;
- back : `Delices_du_pays_backend/Dockerfile` (Maven → JRE 21) ;
- le `docker-compose.yml` racine construit les deux images et les relie à MongoDB.

## 2. Démarrage rapide

```bash
cp .env.example .env          # facultatif : les défauts suffisent en local
docker compose up -d --build
```

| Quoi | URL |
|---|---|
| Application (client + personnel) | http://localhost:8081 |
| Table 3 (QR) | http://localhost:8081/t/3 |
| API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| MongoDB | localhost:27017 |

Comptes : `serveur1@lesdelicesdupays.cm` / `cuisinier1@lesdelicesdupays.cm`,
mot de passe `Delices2026!`.

Développement sans Docker pour le front : voir `docs/GUIDE-DEMARRAGE.md`.

## 3. Règles à ne pas casser

1. **MVC strict côté front** : `src/models/` (données, API), `src/views/`
   (présentation pure), `src/controllers/` (orchestration). Aucun `fetch`
   direct dans une vue ou un contrôleur : tout passe par
   `src/models/apiClient.js`.
2. **API en URL relative** : `VITE_API_URL` reste vide. Le proxy (Vite en dev,
   nginx en prod) relaie `/api` et `/kds`.
3. **Le proxy retire l'en-tête `Origin`** (`proxy_set_header Origin "";`).
   Sinon le backend répond `403` pour une origine inconnue (IP locale, tunnel).
4. **Session client** : jeton opaque en `sessionStorage`
   (`delices-session-client`), reprise via
   `GET /api/client/session/authenticate`. On ne rappelle **jamais**
   `POST /api/client/session/open` au rechargement.
5. **Un seul appel serveur `PENDING` par session client** : un second appel
   renvoie `409`. Un acquittement déjà fait renvoie aussi `409`.
6. **UI en français**, accents UTF-8, jamais de CDN de polices (tout est
   auto-hébergé dans `public/fonts/`).
7. **PWA** : `devOptions.enabled: false`. Le service worker se teste avec
   `npm run build && npm run preview`, jamais en dev.
8. **Ne pas toucher à `dev-dist/`** : dossier généré, commité par erreur.

## 4. Réel vs simulé (état actuel)

Réel (branché sur l'API) :

- session QR `/t/{numéro}` (`open` + `authenticate`) ;
- carte `GET /api/menu` (repli local si l'API est indisponible) ;
- commandes : création, liste, suivi par polling 5 s, annulation (`409` géré),
  total recalculé côté serveur ;
- appels serveur : `POST /api/client/calls` côté client ;
- personnel : `POST /api/auth/login` (JWT en `sessionStorage`) ;
- appels côté personnel : `GET /api/staff/calls` + `PATCH .../{id}/acknowledge`,
  rafraîchis toutes les 5 s (le champ `tableNumber` évite de deviner l'UUID).

Encore simulé / non branché :

- plan de salle, commandes et encaissements de l'espace service ;
- KDS (écran cuisine) ;
- temps réel STOMP : le backend expose `/topic/staff/{userId}`,
  `/topic/client/session/{sessionId}` et `/topic/kds/orders/...`, mais le front
  ne s'y abonne pas encore — d'où le polling 5 s.

Détail complet : `docs/ETAT-ACTUEL.md`.

## 5. Tests

- Backend : **279 tests** (JUnit 5, Mockito, MockMvc). Tous passent quand un
  MongoDB est joignable ; sans base, seuls les 12 tests de contexte échouent.
- Front : pas de test unitaire. Vérification = `npm run build`, `npm run lint`
  et recette navigateur.

Commandes exactes : `docs/GUIDE-TESTS.md`.

## 6. Documentation

| Fichier | Contenu |
|---|---|
| `docs/ETAT-ACTUEL.md` | travail effectué, décisions, réel/simulé, limites, suite |
| `docs/GUIDE-DEMARRAGE.md` | lancer en Docker ou en dev, comptes, dépannage |
| `docs/GUIDE-DEVELOPPEMENT.md` | ajouter un écran / un endpoint, conventions |
| `docs/GUIDE-TESTS.md` | tests backend, build front, recette manuelle |
| `Delices_du_pays_frontend/AGENTS.md` | détails PWA, polices, pièges du front |
| `Delices_du_pays_backend/README.md` | API, variables d'environnement, Docker |
| `Delices_du_pays_backend/docs/` | documentation historique (audit, Jira, runbook) |

Attention : `Delices_du_pays_backend/docs/Etat-du-projet.md`,
`Journal-Avancement.md` et `Rapport-Integration-Front-Back.md` datent de
l'**audit avant intégration** et décrivent un front encore mocké. Ils sont
conservés comme historique ; l'état courant est `docs/ETAT-ACTUEL.md`.

## 7. Prochaines étapes

1. Brancher STOMP côté front (appels personnel, suivi client) pour remplacer
   le polling.
2. Brancher le KDS et les commandes/encaissements de l'espace service sur
   l'API réelle.
3. Ajouter des tests front (Vitest + Testing Library) et une CI GitHub Actions.
4. Avant toute mise en ligne : changer `JWT_SECRET`, les mots de passe MongoDB
   et `APP_FRONTEND_BASE_URL`.

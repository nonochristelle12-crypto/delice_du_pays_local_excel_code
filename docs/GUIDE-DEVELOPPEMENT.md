# Guide de développement

## 1. Frontend — MVC strict

```
src/
├── models/       données, état, appels API (aucun JSX)
├── views/        composants de présentation purs (props + événements)
├── controllers/  orchestration, handlers, logique métier
├── styles/       CSS, polices
└── assets/       images
```

Règle : une vue ne fait **aucun** appel réseau et ne contient pas de logique
métier. Un modèle ne contient **aucun** JSX. Le contrôleur fait le lien.

### Ajouter un écran

1. **Modèle** (`src/models/monSujetModel.js`) : chargement, cache éventuel,
   appels API via `apiClient`, adaptateurs de données.
2. **Vue** (`src/views/screens/MonSujetView.jsx`) : composant pur, reçoit des
   props et remonte des événements.
3. **Contrôleur** (`src/controllers/monSujetController.js`) : état (`useState`),
   effets (`useEffect`), handlers, messages.
4. **Branchement** : ajouter l'écran dans `src/App.jsx` / `appController.js`,
   et si nécessaire dans `BottomNav` (5 onglets).

### Appels API

Tout passe par `src/models/apiClient.js` (`get`, `post`, `patch`,
`requeteApi`, `ErreurApi`). Jamais de `fetch` dans une vue ou un contrôleur.

```js
import { get, post } from './apiClient';

const donnees = await get('/api/menu');
await post('/api/client/calls', undefined, { token });
```

- URL **relative** : `VITE_API_URL` reste vide.
- Les erreurs portent un `status` : `401` = session expirée, `409` = règle
  métier (déjà appelé, déjà acquitté, annulation refusée).

### Polling (motif utilisé pour commandes et appels)

Références : `src/controllers/serviceController.js` (appels personnel) et
`src/controllers/commandeController.js` (suivi client).

```js
useEffect(() => {
  let annule = false;
  const charger = async () => { /* ... */ };
  charger();
  const id = setInterval(charger, 5000);
  return () => { annule = true; clearInterval(id); };
}, [dependances]);
```

Toujours nettoyer l'intervalle et ignorer les réponses après démontage.

### Stockage local

| Clé | Type | Contenu |
|---|---|---|
| `delices-session-client` | `sessionStorage` | jeton opaque de session client |
| `delices-personnel` | `sessionStorage` | JWT du personnel |
| `delices-panier` | `localStorage` | panier |
| `delices-table` | `localStorage` | table choisie |
| `delices-commandes` | `localStorage` | cache des commandes |
| `delices-annulations-refusees` | `sessionStorage` | refus `409` déjà affichés |
| `delices-options` | `localStorage` | options choisies |
| `delices-favoris`, `delices-notifications` | `localStorage` | préférences |

### PWA et polices

- Ne pas activer le service worker en dev (`devOptions.enabled: false`).
- Tester l'offline avec `npm run build && npm run preview`.
- Ne jamais ajouter de `<link>` Google Fonts : tout est dans `public/fonts/`.
- Après avoir ajouté une icône Material Symbols, relancer
  `scripts/generer-polices.ps1`, sinon l'icône s'affiche en texte.
- Ne pas toucher à `dev-dist/` (généré, versionné par erreur).

### Conventions

- UI en français, accents UTF-8.
- Palette : `--gold`, `--gold-light`, `--gold-dark`, `--chocolat`, `--bg`,
  `--surface-warm`, `--ink` (voir `src/index.css`).
- Pas de TypeScript.

## 2. Backend — couches

```
controller/  → service/ (interface) → service/implementation/
             → repository/ (Spring Data MongoDB) → model/
dto/request  → dto/response
mapper/      conversion entité ↔ DTO
exception/   ApiException + GlobalExceptionHandler
security/    JWT, rôles, CORS, STOMP
config/      Mongo, OpenAPI, WebSocket, scheduling
seeder/      données de démonstration
```

### Ajouter un endpoint

1. **DTO** : `dto/request/MonActionRequest.java` (si besoin),
   `dto/response/MonActionResponse.java`.
2. **Service** : méthode dans l'interface `service/MonService.java`, implémentation
   dans `service/implementation/MonServiceImpl.java`.
3. **Contrôleur** : méthode dans `controller/MonController.java`, avec
   `@Valid`, les codes HTTP corrects (`201`, `204`, `409`…).
4. **Mapper** si l'entité ne doit pas fuiter.
5. **Tests** : test unitaire du service (Mockito) + test du contrôleur
   (MockMvc) + cas d'erreur.

Les erreurs métier passent par `ApiException` / `BusinessRuleException` ;
la réponse a toujours la forme :

```json
{
  "timestamp": "2026-11-27T20:00:00Z",
  "status": 409,
  "code": "CALL_ALREADY_PENDING",
  "message": "Un appel est déjà en attente pour cette session.",
  "path": "/api/client/calls",
  "details": []
}
```

### Sécurité (règles actuelles)

| Route | Accès |
|---|---|
| `/api/auth/login`, `/api/public/**` | public |
| `GET /api/menu/**` | public |
| `/api/client/**` | public au niveau Spring, session validée par le contrôleur |
| `/api/staff/**` | rôles `SERVER` ou `COOK` (JWT) |
| `/api/admin/**` | rôle `ADMIN` |
| `/actuator/health`, `/swagger-ui/**`, `/v3/api-docs/**` | public |
| `/kds/**` | public (négociation STOMP) |

`APP_SECURITY_ENABLED=false` désactive tout (développement uniquement).

### CORS

`APP_CORS_ALLOWED_ORIGINS` liste les origines autorisées. En pratique le front
passe par le même domaine (nginx), donc aucune requête cross-origin : le proxy
**retire `Origin`**. Si vous ajoutez un reverse proxy, faites de même ou ajoutez
l'origine à la liste.

### Base de données

- MongoDB 7, URI via `SPRING_MONGODB_URI` / `SPRING_DATA_MONGODB_URI`.
- Données de démo : `APP_FIXTURES_ENABLED=true`, remise à zéro avec
  `APP_FIXTURES_RESET=true`.
- Les index sont créés au démarrage (`auto-index-creation`).

## 3. Checklist avant de dire « terminé »

1. `npm run build` et `npm run lint` passent.
2. Backend compilé et tests verts (`docs/GUIDE-TESTS.md`).
3. Parcours navigateur vérifié : `/t/3` → commande avec option → suivi →
   annulation → rechargement (session reprise) → appel serveur → apparition
   côté personnel sans rechargement → acquittement.
4. Zéro erreur console, aucune requête vers un CDN externe.
5. Si Docker a changé : `docker compose config` puis rebuild et test sur
   `http://localhost:8081`.

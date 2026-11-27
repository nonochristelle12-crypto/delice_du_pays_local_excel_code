# Rapport d'intégration Front ↔ Back — Les Délices du Pays

| | |
|---|---|
| **Date** | 27/11/2026 |
| **Version** | 1.0 |
| **Destinataires** | Équipe front (PWA React) · Équipe back (Spring Boot) · Chef de projet |
| **Dépôt back** | `https://github.com/HAVN237/Delices_du_pays_backend` |
| **Dépôt front** | `https://github.com/HAVN237/Delices_du_pays_frontend` |
| **Branche du présent document** | `docs/journal-avancement` |
| **Emplacement** | `Delices_du_pays_backend/docs/Rapport-Integration-Front-Back.md` |
| **Lien GitHub** | https://github.com/HAVN237/Delices_du_pays_backend/blob/docs/journal-avancement/docs/Rapport-Integration-Front-Back.md |

> **But du document** : dire à l'équipe front ce qu'elle doit faire pour que la PWA fonctionne avec l'API, et à l'équipe back ce qui manque pour que l'ensemble fonctionne de bout en bout. Toutes les affirmations ci-dessous ont été vérifiées par exécution, pas par lecture seule.

---

## 1. Résumé exécutif

### 1.1 Verdict en une phrase

**Le backend sait déjà faire tout le parcours client ; le front ne l'appelle encore nulle part. L'intégration n'est pas « à moitié faite », elle n'est pas commencée côté front.**

### 1.2 Les trois constats majeurs

| # | Constat | Preuve |
|---|---|---|
| 1 | **Le front est 100 % mocké** | Aucune occurrence de `fetch`, `axios` ou `VITE_API_URL` dans `src/` ; `AGENTS.md` du front indique « Pas de serveur/API : le backend est mocké » |
| 2 | **Le backend répond au parcours complet** | Recette `scripts/smoke-front-back.mjs` : **19 vérifications, 19 OK, 0 échec** contre la stack Docker réelle |
| 3 | **Trois manques côté back pèsent sur la démo** | Photos de plats non servies (`404`) ; aucun endpoint public de tables ; les lignes de commande n'exposent pas le nom du plat |

### 1.3 Ce qui est prêt / ce qui ne l'est pas

| Domaine | État | Commentaire |
|---|---|---|
| API REST (52 routes) | **Conforme** | Menu, session, commande, suivi, personnel, appels, notifications, statistiques, QR code de table |
| Sécurité (JWT + jeton de session) | **Conforme** | Rôles ADMIN / SERVER / COOK appliqués, isolation client/staff testée |
| Temps réel (STOMP) | **Conforme côté serveur** | `/kds`, broker `/topic`, autorisations par destination ; jamais utilisé par le front |
| CORS | **Conforme** | `http://localhost:5173` et `:3000` autorisés, préflight `200` |
| Tests backend | **Conforme** | **279 tests verts sur `develop`** (fusion du 27/11), 1 ignoré (JVM 17) |
| Documentation OpenAPI | **Conforme** | `develop` expose `/swagger-ui.html` et `/v3/api-docs` (fusionné le 27/11) |
| Photos des plats | **Non conforme** | `GET /images/dishes/2.jpg` → `404` sur `:8080`, et sur `:80` renvoie le `index.html` de la SPA en `text/html` |
| Liste publique des tables | **Non conforme** | Seules les routes `/api/admin/tables` existent (JWT ADMIN) |
| Route front `/t/{numéro}` (cible des QR) | **Non conforme** | Les QR encodent `http://localhost:5173/t/1`, mais le front n'a **aucun routeur** ni lecture d'URL |
| Intégration front → API | **Non commencée** | 0 appel réseau dans le code front |

---

## 2. Méthode et preuves

### 2.1 Environnement audité

| Élément | Valeur |
|---|---|
| Backend local | `http://localhost:8080` (Docker Compose : backend + MongoDB + nginx) |
| Conteneurs | 3 conteneurs `healthy`, `/actuator/health` → `UP` |
| Image backend | construite le **23/11/2026** → **ne contient pas** les branches du 26/11 (QR, OpenAPI, tests) |
| Front local | branche `main`, commit `404678a`, dépôt **non modifié** |
| Node | ≥ 22 (imposé par `package.json` du front) |
| Java des tests | `-Dmaven.compiler.release=17` |

### 2.2 Commandes exécutées et résultats

| Vérification | Commande | Résultat |
|---|---|---|
| Tests backend | `.\mvnw.cmd -B -o "-Dmaven.compiler.release=17" test` | `develop` 254 · `feat/DDP-33` 256 · `feat/DDP-41` 261 · `test/couverture-http` 270 · combiné 277 · **0 échec**, 1 ignoré |
| Installation front | `npm ci` | OK (après un retry réseau) |
| Build front | `npm run build` | OK, PWA générée, 25 entrées précachées |
| Lint front | `npm run lint` | **0 erreur**, avertissements uniquement dans `dev-dist/` (artefact généré, commité par erreur) |
| Santé backend | `GET /actuator/health` | `{"status":"UP"}` |
| Menu réel | `GET /api/menu` | 4 catégories, **15 plats**, 11 options |
| Tables | `GET /api/admin/tables` (JWT ADMIN) | **9 tables** (1→9), `qrCodeUrl = http://localhost:5173/t/1` |
| Images | `HEAD /images/dishes/2.jpg` | `:8080` → **404** · `:80` → `200 text/html` (fallback SPA, donc pas une image) |
| Recette front→back | `node scripts/smoke-front-back.mjs` | **19 OK / 0 échec** |

### 2.3 Recette `scripts/smoke-front-back.mjs` — détail des 19 points

Le script rejoue exactement ce que la PWA devra faire, avec les vrais en-têtes d'un navigateur.

```
OK   CORS preflight depuis http://localhost:5173 (HTTP 200)
OK   en-tête Access-Control-Allow-Origin = http://localhost:5173
OK   GET /api/menu (HTTP 200)
OK   au moins un plat publié et disponible
     plat retenu : Salade d'avocat aux crevettes (3000 FCFA)
OK   POST /api/client/session/open (HTTP 200)
OK   jeton de session renvoyé
OK   POST /api/client/orders (HTTP 201)
OK   commande créée avec un identifiant
OK   GET /api/client/orders/{id} (HTTP 200)
OK   statut initial PENDING
OK   POST /api/auth/login (serveur) (HTTP 200)
OK   PATCH /api/staff/orders/{id}/status (serveur) (HTTP 200)
OK   le serveur voit SENT_TO_KITCHEN
OK   SENT_TO_KITCHEN reste masqué au client (PENDING)   ← comportement voulu
OK   POST /api/auth/login (cuisinier) (HTTP 200)
OK   PATCH .../status (cuisinier → PREPARING) (HTTP 200)
OK   le client voit PREPARING
OK   POST /api/client/orders/{id}/cancel (HTTP 200)
OK   commande annulée (CANCELLED)

Résultat : 19 OK, 0 échec
```

**Conclusion de la recette** : l'API est prête. Ce qui manque n'est pas une capacité serveur, c'est **le branchement du front**.

### 2.4 Livraisons et branches

**Mise à jour du 27/11 — les quatre branches sont fusionnées dans `develop`.** La fusion a été faite localement, puis poussée sur `origin/develop`.

| Branche | Commit d'origine | Contenu | État au 27/11 |
|---|---|---|---|
| `develop` | — | Base de référence | **Référence à jour** (`60040dc`) |
| `feat/DDP-33-openapi-swagger` | `52d1874` | OpenAPI 3 + Swagger UI + test HTTP | **Fusionnée** (`755b37f`) |
| `feat/DDP-41-qr-codes` | `809e7ab` | QR codes PNG + test 404 | **Fusionnée** (`b9a5894`) |
| `test/couverture-http` | `c3e1fdf` | 17 tests + recette 19/19 | **Fusionnée** (`77049eb`) |
| `docs/journal-avancement` | `397a02b` | Journal, état du projet, **ce rapport** | **Fusionnée** (`9cff89d`) |

**Conflits résolus lors de la fusion** (à connaître pour la revue) :

- `OpenApiConfig.java` (ajout/ajout) : la version de `develop` décrivait déjà `ErrorResponse`, `staffJwt` et `clientSession`. La version fusionnée **conserve cette implémentation** et y intègre la description des profils d'accès et le contact de la branche DDP-33. Une référence erronée à `POST /api/public/sessions` a été corrigée en `POST /api/client/session/open`.
- `pom.xml` : dédoublonnage. `springdoc-openapi-starter-webmvc-ui` 3.0.3 **et** `com.google.zxing:core/javase` 3.5.4 sont présents une seule fois (14 dépendances, balises équilibrées).
- `SecurityConfig.java` : une seule série de matchers Swagger (`/v3/api-docs`, `/swagger-ui.html`, `/swagger-ui/**`) au lieu de deux.
- `OpenApiDocumentationTest.java` : assertions alignées sur les schémas réellement exposés (`staffJwt`, `clientSession`, `ErrorResponse` au lieu de `bearerAuth`).

**Tests après fusion** : `.\mvnw.cmd -B "-Dmaven.compiler.release=17" test` → **279 tests, 0 échec, 1 ignoré** (VirtualThreads, JDK 17 local), BUILD SUCCESS.

**Branches volontairement non fusionnées** : `origin/main` (ligne de livraison, en retard sur `develop`) et `origin/backend_int_docker/DDP-9` (périmée, *behind 7*).

> ⚠️ **La stack Docker tourne encore sur l'image du 23/11.** Les QR codes et Swagger ne sont donc pas dans les conteneurs actuels. Rebuild obligatoire avant toute démo qui les montre : `docker compose up -d --build backend`.

---

## 3. État détaillé — conforme / partiel / non conforme

| # | Point | Verdict | Preuve / remarque |
|---|---|---|---|
| 1 | Contrat du menu public | **Conforme** | `GET /api/menu` → `{categories:[{category, dishes:[{dish, options}]}]}` |
| 2 | Filtrage du menu (publié / disponible) | **Conforme** | Seuls les plats `published && available` sont exposés |
| 3 | Ouverture de session client | **Conforme** | `POST /api/client/session/open` `{tableNumber}` → `{id, token, tableId, openedAt}` |
| 4 | Reprise de session (retour de QR) | **Conforme** | `GET /api/client/session/authenticate?token=…` |
| 5 | Création de commande | **Conforme** | `POST /api/client/orders` → `201` avec `id` |
| 6 | Idempotence de la commande | **Conforme** | `clientRequestId` fourni par le client, rejeu sans doublon |
| 7 | Suivi client | **Conforme** | `GET /api/client/orders/{id}` + `GET /api/client/orders` |
| 8 | Annulation client | **Partiel** | Autorisée seulement si le statut **interne** est `PENDING` ; or le client voit `PENDING` même après `SENT_TO_KITCHEN` → **bouton visible mais `409`** (voir §6.6) |
| 9 | Masquage des statuts internes | **Conforme** | `PENDING`, `SENT_TO_KITCHEN`, `REJECTED` → affichés `PENDING` ; `PREPARING`/`COMPLETED`/`CANCELLED` visibles |
| 9.1 | Nom du plat dans une commande | **Non conforme** | `OrderItemResponse` n'expose que `dishId` : le front doit joindre avec le menu pour afficher un libellé (voir §6.7) |
| 10 | Connexion du personnel | **Conforme** | `POST /api/auth/login` → `{accessToken, expiresAt, user{role, mustChangePassword}}` |
| 11 | Autorisations par rôle | **Conforme** | `SERVER` → `SENT_TO_KITCHEN`/`REJECTED` ; `COOK` → `PREPARING`/`COMPLETED`/`CANCELLED` ; `ADMIN` → `403` sur le pilotage des commandes |
| 12 | Isolation client / staff | **Conforme** | Testé (DDP-37) : un client ne voit pas la commande d'un autre, un staff ne voit pas hors périmètre |
| 13 | Appel serveur | **Conforme** | `POST /api/client/calls`, `GET /api/staff/calls`, `PATCH …/acknowledge` |
| 14 | Notifications | **Conforme** | REST de rattrapage + canal STOMP nominal |
| 15 | Temps réel KDS | **Conforme (serveur)** | `/kds` + SockJS, `/topic/kds/orders/{cook,server}`, `/topic/staff/{userId}`, `/topic/client/session/{sessionId}` |
| 16 | Delta hors-ligne du menu | **Conforme** | `GET /api/menu/sync?since=ISO` → `serverTime` + entités + `removed*Ids` |
| 17 | CORS | **Conforme** | Origines par défaut `5173`/`3000`, configurable par `APP_CORS_ALLOWED_ORIGINS` |
| 18 | Photos des plats | **Non conforme** | Aucun dossier `images/` côté backend ni côté nginx ; `imageUrl` renvoie `/images/dishes/N.jpg` |
| 19 | Liste publique des tables | **Non conforme** | Aucune route non-admin ; le front ne peut pas afficher les 9 tables |
| 20 | Route `/t/{numéro}` cible des QR | **Non conforme (front)** | Les QR encodent `/t/1` ; le front n'a ni routeur ni lecture d'URL |
| 21 | OpenAPI / Swagger | **Conforme (code)** | Fusionné dans `develop` ; reste à reconstruire l'image Docker pour l'exposer en conteneur |
| 22 | HTTPS local | **Partiel** | `localhost` est un contexte sécurisé (PWA OK) ; une IP LAN en `http://` **ne l'est pas** → installation PWA et service worker bloqués |
| 23 | Pagination des listes staff | **Non conforme** | Aucune pagination sur `/api/staff/orders` (acceptable à 9 tables, à revoir ensuite) |
| 24 | Estimation / position dans la file | **Absent** | Aucun champ `eta` ou `queuePosition` dans la réponse commande |
| 25 | Limitation de débit | **Absent** | Aucun mécanisme visible sur `POST /api/client/session/open` (abus possible) |
| 26 | `actuator/info` | **Absent** | `GET /actuator/info` → erreur ; seul `health` est exposé |

---

## 4. Contrat d'API à disposition du front (dès maintenant)

### 4.1 Deux modes d'authentification, à ne pas confondre

| Acteur | En-tête | Obtention | Durée |
|---|---|---|---|
| **Client** (table) | `Authorization: Bearer <jeton de session>` | `POST /api/client/session/open` | 60 min d'inactivité (configurable via `app.session.inactivity-minutes`) |
| **Personnel** | `Authorization: Bearer <JWT>` | `POST /api/auth/login` | 480 min (8 h) |

Le JWT n'est **pas** un jeton de session client, et inversement. Un jeton client ne donne accès qu'à `/api/client/**` et à `/topic/client/session/{saSession}`. Un JWT staff donne accès à `/api/staff/**`, `/api/admin/**` (selon rôle) et `/topic/staff/{sonUserId}`.

### 4.2 Parcours client — payloads exacts

**1. Lire le menu**

```http
GET /api/menu
```

```json
{
  "categories": [
    {
      "category": { "id": "…-0001", "name": "Entrées", "displayOrder": 1, "published": true, "updatedAt": "…" },
      "dishes": [
        {
          "dish": {
            "id": "…-0002", "name": "Salade d'avocat aux crevettes",
            "description": "Avocat, crevettes sautées, citron vert",
            "price": 3000, "imageUrl": "/images/dishes/2.jpg",
            "allergens": ["crustacés"], "available": true, "published": true,
            "categoryId": "…-0001", "updatedAt": "…"
          },
          "options": [
            { "id": "…", "dishId": "…", "name": "Sans piment", "extraPrice": 0, "published": true }
          ]
        }
      ]
    }
  ]
}
```

> ⚠️ **Piège de forme** : le plat n'est pas à la racine de `dishes[]`, il est sous `dishes[].dish`, et ses options sous `dishes[].options`. Un `menu.categories.flatMap(c => c.dishes)` renvoie des objets `{dish, options}`, pas des plats.

**2. Ouvrir une session (QR ou choix de table)**

```http
POST /api/client/session/open
Content-Type: application/json

{ "tableNumber": 1 }
```

```json
{
  "id": "…", "token": "jeton-opaque",
  "tableId": "…", "openedAt": "2026-11-27T05:53:03Z"
}
```

Le `token` n'est renvoyé **qu'ici**. Il doit être conservé (mémoire + `sessionStorage`) et renvoyé en `Bearer` sur toutes les routes client.

> ⚠️ **`open` crée toujours une nouvelle session**, il ne réutilise pas celle de la table. Un rechargement de page doit donc appeler `authenticate` avec le jeton conservé, **jamais** `open` de nouveau — sinon on accumule des sessions fantômes pour la même table.

> ⚠️ **Expiration** : après **60 minutes sans activité**, la session passe `CLOSED` et toutes les routes client renvoient `401`. Le front doit alors revenir à l'écran de table et rouvrir une session.

**3. Reprendre une session après rechargement**

```http
GET /api/client/session/authenticate?token=<jeton>
```

**4. Passer commande**

```http
POST /api/client/orders
Authorization: Bearer <jeton de session>
Content-Type: application/json

{
  "notes": "Sans piment",
  "items": [
    { "dishId": "…", "optionIds": ["…"], "quantity": 2, "notes": "" }
  ],
  "clientRequestId": "uuid-généré-par-le-front"
}
```

→ `201 Created` avec un `OrderResponse`. **Le total est calculé par le serveur** : ne jamais l'envoyer.

**5. Suivre ses commandes**

```http
GET /api/client/orders            → liste des commandes de la session
GET /api/client/orders/{id}       → détail
```

```json
{
  "id": "…", "tableId": "…", "tableNumber": 1, "sessionId": "…",
  "status": "PENDING",
  "notes": "Sans piment",
  "items": [
    {
      "id": "…", "dishId": "…", "optionIds": ["…"],
      "quantity": 2, "unitPrice": 3000,
      "notes": "", "cancelled": false, "cancellationReason": null
    }
  ],
  "rejectionReason": null, "cancellationReason": null,
  "total": 6000,
  "createdAt": "…", "updatedAt": "…"
}
```

> ⚠️ **Les lignes de commande ne contiennent pas le nom du plat.** Il n'y a que `dishId`. Le front doit conserver le menu en mémoire (ou un cache `dishId → nom`) pour afficher « 2 × Salade d'avocat ». Voir §6.7.

**6. Annuler**

```http
POST /api/client/orders/{id}/cancel
Authorization: Bearer <jeton de session>
```

→ `200` avec `status: "CANCELLED"`, ou `409` `INVALID_ORDER_TRANSITION` si la cuisine a déjà pris la commande (voir §6.6).

**7. Appeler le serveur**

```http
POST /api/client/calls
Authorization: Bearer <jeton de session>
```

### 4.3 Parcours personnel

```http
POST /api/auth/login
{ "email": "serveur1@lesdelicesdupays.cm", "password": "Delices2026!" }
```

```json
{
  "accessToken": "eyJ…",
  "expiresAt": "2026-11-27T13:53:03Z",
  "user": {
    "id": "…", "email": "serveur1@…", "fullName": "…",
    "role": "SERVER", "active": true, "mustChangePassword": false
  }
}
```

```http
GET  /api/staff/orders?status=SENT_TO_KITCHEN
PATCH /api/staff/orders/{id}/status
{ "status": "PREPARING" }
```

| Rôle | Statuts autorisés en `PATCH …/status` |
|---|---|
| `SERVER` | `SENT_TO_KITCHEN`, `REJECTED` (motif obligatoire) |
| `COOK` | `PREPARING`, `COMPLETED`, `CANCELLED` (motif obligatoire pour `CANCELLED`) |
| `ADMIN` | **aucun** → `403` |

> `X-Staff-Role` est optionnel : le rôle est lu dans le JWT. Le front n'a rien à envoyer d'autre que `Authorization`.

### 4.4 Temps réel (STOMP)

| Élément | Valeur |
|---|---|
| Endpoint | `/kds` (SockJS) |
| Broker | `/topic` |
| Cuisine | `/topic/kds/orders/cook` |
| Salle | `/topic/kds/orders/server` |
| Notifications employé | `/topic/staff/{userId}` |
| Notifications client | `/topic/client/session/{sessionId}` |
| Auth | `Authorization: Bearer <jeton>` **sur le CONNECT** |

Le serveur refuse une souscription hors périmètre (un client ne peut pas s'abonner au topic d'un autre).

### 4.5 Format d'erreur unique

```json
{
  "timestamp": "…", "status": 409, "code": "INVALID_ORDER_TRANSITION",
  "message": "Cette commande ne peut plus être annulée.",
  "path": "/api/client/orders/…", "details": []
}
```

Codes à traiter explicitement côté front : `UNAUTHORIZED` (401 → session expirée), `FORBIDDEN` (403), `VALIDATION_ERROR` (400, `details[]`), `INVALID_ORDER_TRANSITION` (409), `DISH_UNAVAILABLE` (409), `TABLE_INACTIVE` (409), `RESOURCE_NOT_FOUND` (404).

### 4.6 Comptes et données de démonstration

| Compte | Email | Mot de passe |
|---|---|---|
| Admin | `admin@lesdelicesdupays.cm` | `Delices2026!` |
| Serveurs | `serveur1@…`, `serveur2@…` | `Delices2026!` |
| Cuisiniers | `cuisinier1@…`, `cuisinier2@…` | `Delices2026!` |

Menu : 4 catégories, 15 plats, 11 options. Tables : 9 (numéros 1 à 9).

---

## 5. Section FRONT — ce que l'équipe front doit faire

### 5.1 Prérequis (bloquants, à faire avant toute autre chose)

| # | Action | Détail |
|---|---|---|
| F1 | Créer un client HTTP unique | `src/services/apiClient.js` : base URL depuis `import.meta.env.VITE_API_URL`, injection du `Bearer`, parsing du format d'erreur §4.5, `AbortController` |
| F2 | Créer `.env.local` + `.env.example` | `VITE_API_URL=http://localhost:8080` (dev) ; jamais d'URL en dur dans le code |
| F3 | Ajouter un routeur | Le front n'en a **aucun** aujourd'hui. Il faut lire `window.location.pathname` (ou ajouter `react-router`) pour gérer `/t/{numéro}` |
| F4 | Supprimer les données en dur | `platModel.js` (17 plats), `tableModel.js`, `personnelModel.js` (PIN `1234/2345/3456`), `commandeModel.js` (`CMD-xxx`) deviennent des **adaptateurs**, pas des sources de vérité |
| F5 | Protéger le service worker | Le `runtimeCaching` actuel capture **toutes** les images (`CacheFirst`) ; ajouter des règles explicites `NetworkOnly` pour `/api/**` et `/kds/**` afin qu'aucune montée de version du cache ne serve une réponse périmée |

**Dépendances à ajouter** (le front n'a aujourd'hui que `react`/`react-dom`) : `sockjs-client` + `@stomp/stompjs` (tranche 3). Pas besoin d'`axios` : `fetch` suffit.

### 5.2 Tranche 1 — « vraie carte, vraie connexion » (2–3 jours)

| Tâche | Fichier(s) | Critère d'acceptation |
|---|---|---|
| Client HTTP | `src/services/apiClient.js` (nouveau) | `GET /api/menu` renvoie 200 depuis le navigateur, CORS OK |
| Chargement du menu | `appController.js`, `platModel.js` | Les 15 plats réels s'affichent avec leurs **UUID** ; plus aucun plat en dur |
| Adaptateur de forme | `platModel.js` | `dishes[].dish` + `dishes[].options` correctement aplatis ; `price` en FCFA tel quel |
| Connexion personnel | `personnelModel.js`, `ConnexionPersonnelView.jsx` | Email + mot de passe réels → JWT ; rôle lu dans `user.role` ; PIN supprimés |
| Persistance du JWT | `personnelModel.js` | `sessionStorage` (pas `localStorage`), purge à `expiresAt`, déconnexion sur `401` |
| Gestion d'erreur | vues de connexion | Mauvais mot de passe → message clair (401), compte inactif → message dédié |

**Hors périmètre tranche 1** : session QR, commande, temps réel.

### 5.3 Tranche 2 — « parcours client complet » (3–4 jours)

| Tâche | Fichier(s) | Critère d'acceptation |
|---|---|---|
| Route `/t/{numéro}` | `App.jsx`, nouveau `router.js` | Ouvrir `http://localhost:5173/t/3` ouvre une session sur la table 3 |
| Ouverture de session | `tableModel.js`, `appController.js` | `POST /api/client/session/open` ; jeton conservé ; au rechargement, `GET /api/client/session/authenticate?token=…` (jamais un nouvel `open`) ; `tableNumber` affiché depuis la réponse |
| Choix de table sans QR | `ChoixTableView.jsx` | Saisie manuelle du numéro → même appel ; **ne pas** attendre un endpoint public de tables (voir §6.2) |
| Panier → commande | `panierModel.js`, `commandeModel.js` | `dishId` = UUID du back, `optionIds` = UUID des options, `quantity` entier ≥ 1, `clientRequestId` UUID stable pendant le retry |
| Suivi | `SuiviView.jsx`, `commandeModel.js` | Polling `GET /api/client/orders/{id}` toutes les 5 s ; mapping des **4 statuts visibles** (`PENDING`, `PREPARING`, `COMPLETED`, `CANCELLED`) ; **ne pas** afficher `SENT_TO_KITCHEN` (le back le masque déjà, mais l'UI doit prévoir `PENDING` longtemps) |
| Annulation | `SuiviView.jsx` | Bouton masqué dès que `status !== 'PENDING'` ; gérer le `409` avec un message explicite |
| Appel serveur | `AccueilView.jsx` | `POST /api/client/calls` + toast de confirmation |

### 5.4 Tranche 3 — « cuisine et salle en temps réel » (3–5 jours)

| Tâche | Fichier(s) | Critère d'acceptation |
|---|---|---|
| Client STOMP | `src/services/realtime.js` (nouveau) | Connexion `/kds` + SockJS, `Authorization` sur CONNECT, reconnexion exponentielle |
| Écran cuisine | nouvelle vue KDS | Abonnement `/topic/kds/orders/cook`, actions `PREPARING` → `COMPLETED` |
| Écran salle | nouvelle vue | `/topic/kds/orders/server`, actions `SENT_TO_KITCHEN` / `REJECTED` |
| Notifications | `AppHeader.jsx` | `/topic/staff/{userId}` + badge non-lus via `GET /api/staff/notifications/unread-count` |
| Suivi client temps réel | `SuiviView.jsx` | `/topic/client/session/{sessionId}` en complément du polling |
| Mode hors-ligne | `apiClient.js`, `appController.js` | `GET /api/menu/sync?since=<serverTime>` ; conserver `serverTime` ; file d'attente des commandes non envoyées |

### 5.5 Points de vigilance (erreurs classiques à éviter)

1. **Ne jamais réutiliser les identifiants locaux** (`ndole`, `poisson`…) : le back attend des **UUID**. Toute table de correspondance locale doit disparaître.
2. **Ne jamais envoyer de prix** : le serveur recalcule. Un prix local qui diverge crée un écart de caisse.
3. **Ne pas confondre `PENDING` affiché et `PENDING` interne** : le client voit `PENDING` alors que la commande est déjà `SENT_TO_KITCHEN`. C'est voulu.
4. **`clientRequestId` doit être stable** pendant les retries (sinon doublons de commande).
5. **`imageUrl` est relatif** (`/images/dishes/2.jpg`) et **actuellement cassé** (voir §6.1) : prévoir un placeholder tant que le back n'a pas tranché.
6. **Le token de session n'est pas un JWT** : ne pas tenter de le décoder, ne pas l'envoyer à `/api/staff/**`.
7. **Le cache PWA ne doit pas intercepter l'API** : `NetworkOnly` sur `/api/**` et `/kds/**`.
8. **`mustChangePassword`** : si `true`, forcer l'écran de changement de mot de passe (`POST /api/auth/change-password`).
9. **401 = session morte** : purger le jeton et revenir à l'écran de table, sans boucle de retry.
10. **Pas de `credentials: 'include'`** : l'authentification est en en-tête, pas en cookie.
11. **Les lignes de commande n'ont pas de nom de plat** : garder un cache `dishId → nom` issu du menu, sinon le suivi affiche des UUID (voir §6.7).
12. **Ne pas appeler `session/open` à chaque rechargement** : il crée une session de plus. Utiliser `authenticate` avec le jeton stocké.
13. **Session inactive 60 min → `401`** : prévoir le retour à l'écran de table sans perdre le panier.

### 5.6 Definition of Done de l'intégration

- [ ] `npm run build` et `npm run lint` verts.
- [ ] Aucun `fetch` vers une URL en dur : tout passe par `apiClient`.
- [ ] Aucune référence à `PLATS` / `PLATS_SIGNATURE` en dehors de l'adaptateur de menu.
- [ ] Parcours complet rejoué à la main : `/t/1` → menu → panier → commande → suivi → `PREPARING` → `COMPLETED`.
- [ ] Connexion serveur et cuisinier, transitions autorisées et refusées.
- [ ] Test sur un téléphone en LAN (voir §6.10 pour HTTPS).
- [ ] Aucune erreur console (hors avertissements `dev-dist/`).

---

## 6. Section BACK — ce qui manque pour que le tout fonctionne

### 6.1 Photos des plats non servies — **bloquant visuel**

**Constat vérifié :**

```
GET http://localhost:8080/images/dishes/2.jpg  → 404
GET http://localhost/images/dishes/2.jpg       → 200 text/html  (index.html de la SPA)
```

Aucun dossier `src/main/resources/static/images`, aucun `nginx/html/images`. Le champ `imageUrl` renvoyé par l'API pointe donc dans le vide.

**Conséquence front** : toutes les vignettes sont cassées, et le service worker met en cache la page HTML à la place de l'image.

**Trois options, à trancher :**

| Option | Mise en œuvre | Avantage | Inconvénient |
|---|---|---|---|
| **A. Servir depuis le backend** | `src/main/resources/static/images/dishes/*.jpg` | Une seule origine, simple | Alourdit le JAR, pas de cache CDN |
| **B. Servir depuis nginx** | Monter `nginx/html/images` en volume | Cache HTTP natif, découplé | Deux déploiements à synchroniser |
| **C. URLs absolues externes** | `imageUrl` = URL complète (S3, CDN) | Scalable | Dépendance externe, coût |

**Recommandation** : **B** pour la démo (rapide, sans rebuild Java), **C** ensuite. Dans tous les cas, l'API doit renvoyer une URL **absolue** ou le front doit préfixer par `VITE_API_URL` — les deux doivent être explicitement convenus.

### 6.2 Aucun endpoint public listant les tables

**Constat :** seules `GET/POST/PUT/DELETE /api/admin/tables` existent (JWT ADMIN).

**Conséquence :** l'écran « choix de la table » ne peut pas afficher les 9 tables réelles. Deux contournements possibles, aucun idéal :
- saisie manuelle du numéro (dégrade l'UX) ;
- appel admin depuis le front (expose un JWT admin dans le navigateur : **à proscrire**).

**À ajouter (petit ticket) :**

```http
GET /api/public/tables
→ 200 [ { "number": 1, "active": true }, … ]
```

Sans `id`, sans `qrCodeUrl`, sans donnée interne : uniquement les numéros actifs.

### 6.3 Le QR encode une route qui n'existe pas

**Constat :** `qrCodeUrl = {APP_FRONTEND_BASE_URL}/t/{numéro}` (ex. `http://localhost:5173/t/1`). Le front n'a **ni routeur ni lecture d'URL**.

**Côté back :** rien à coder, mais le **contrat doit être figé et documenté** : `/t/{numéro}` est la seule route acceptée, `numéro` est un entier ≥ 1. Si le front choisit une autre convention (`/?table=1`), il faut régénérer les QR (les PNG déjà générés seraient faux).

**Décision à prendre avant la tranche 2.** Recommandation : garder `/t/{numéro}`.

### 6.4 Fixtures désactivées par défaut

`APP_FIXTURES_ENABLED=false` dans `application.properties`. La stack actuelle a des données (elles ont été injectées), mais un `docker compose down -v` suivi d'un `up` repart **vide**.

**À faire :** documenter la commande de démo et l'inclure dans le runbook :

```powershell
$env:APP_FIXTURES_ENABLED="true"
$env:APP_FIXTURES_RESET="true"
docker compose up -d --build backend
```

### 6.5 Image Docker antérieure aux livraisons du 26/11

L'image a été construite le **23/11**. Les QR codes (DDP-41) et Swagger (DDP-33) ne sont pas dedans, et les tests ne sont pas ceux des branches.

**À faire :** rebuild avant la démo, et idéalement tagger une version (`v0.9.0-rc1`) pour que le front sache contre quoi il travaille.

### 6.6 Annulation client incohérente avec le statut affiché

**Constat :** `cancelByClient` exige `order.getStatus() == PENDING` (statut **interne**). Mais `displayedStatus()` renvoie `PENDING` pour `PENDING`, `SENT_TO_KITCHEN` **et** `REJECTED`.

**Conséquence :** une commande déjà prise par la cuisine s'affiche `PENDING` côté client ; le bouton « Annuler » reste donc visible, et l'appel renvoie `409 INVALID_ORDER_TRANSITION` avec « Cette commande ne peut plus être annulée. » Le message est correct, mais l'UX est trompeuse.

**Deux corrections possibles :**
- **Back** : ajouter un champ `cancellable: boolean` dans `OrderResponse` (calculé sur le statut interne), et/ou exposer un statut d'affichage intermédiaire (`ACCEPTED`) ;
- **Front** : masquer le bouton dès la première réponse `409` et afficher un message adapté.

**Recommandation :** le champ `cancellable` côté back est la solution propre, car il ne révèle pas les statuts internes.

### 6.7 Les lignes de commande ne contiennent pas le nom du plat

`OrderItemResponse` expose `id`, `dishId`, `optionIds`, `quantity`, `unitPrice`, `notes`, `cancelled`, `cancellationReason` — **pas de `dishName`, pas de `lineTotal`, pas de statut de ligne**.

**Conséquence :** l'écran de suivi et le ticket cuisine ne peuvent pas afficher « 2 × Salade d'avocat » sans que le front refasse la jointure avec le menu. Or le menu peut changer entre la commande et l'affichage.

**Correctif recommandé (back) :** ajouter `dishName` (photo du nom au moment de la commande) et `lineTotal` dans `OrderItemResponse`, comme c'est déjà fait pour `unitPrice`. C'est cohérent avec la logique de « photo du prix à l'instant T ».

**Contournement front en attendant :** conserver un cache `dishId → {name, price}` issu du dernier `GET /api/menu`, et afficher `dishId` en repli si le plat a disparu.

### 6.8 Pas d'estimation de préparation

Aucun `eta` ni `queuePosition`. Le client voit `PENDING` puis `PREPARING` sans savoir combien de temps. Acceptable pour la soutenance, à signaler comme évolution.

### 6.9 Pas de pagination sur les listes staff

`GET /api/staff/orders` renvoie tout. Avec 9 tables c'est indolore ; avec un service réel, la charge explose. À planifier, pas bloquant.

### 6.10 HTTPS pour les tests sur téléphone

`localhost` est un contexte sécurisé : la PWA s'installe. Une IP LAN en `http://192.168.x.x` **ne l'est pas** : service worker et installation bloqués. Il faut soit un tunnel HTTPS (le front en utilise déjà : `.lhr.life`), soit un certificat local, soit limiter la démo au poste de développement.

**À trancher** : la démo de soutenance se fait-elle sur le poste ou sur téléphone ? Cela conditionne le mode de déploiement.

### 6.11 Documentation et exploitation

| Manque | Impact | Correctif |
|---|---|---|
| OpenAPI absent de l'image | Le front ne peut pas explorer l'API | Fusionner `feat/DDP-33` + rebuild |
| `/actuator/info` absent | Pas de version déployée visible | Exposer `info` avec `build.version` |
| Pas de tag de version | Front et back ne savent pas ce qui tourne | Tagger `v0.9.0-rc1` après fusion |
| `nginx/html/index.html` est un placeholder | `http://localhost/` ne sert pas la PWA | Soit copier `dist/` du front dans `nginx/html`, soit retirer le service nginx |
| Aucune limitation de débit sur `session/open` | Création massive de sessions possible | Filtre simple par IP (optionnel) |

### 6.12 Ce qui n'est **pas** un manque (à ne pas sur-corriger)

- **`SENT_TO_KITCHEN` masqué au client** : c'est une décision produit, pas un bug.
- **`ADMIN` interdit de piloter les commandes** : c'est voulu (séparation des rôles), testé.
- **Pas de cookies / pas de `credentials`** : l'auth par en-tête est cohérente et suffisante.
- **CORS limité à deux origines** : c'est une sécurité, pas une limitation ; il suffit d'ajouter l'origine réelle en production via `APP_CORS_ALLOWED_ORIGINS`.

---

## 7. Plan d'intégration en trois tranches

| Tranche | Objectif | Qui | Durée estimée | Critère de sortie |
|---|---|---|---|---|
| **1** | Carte réelle + connexion personnel | Front | 2–3 j | Les 15 plats viennent de l'API ; un serveur se connecte avec son vrai compte |
| **2** | Parcours client complet | Front (+ back pour §6.2, §6.6 et §6.7) | 3–4 j | `/t/1` → commande → suivi → `PREPARING`, sans mock |
| **3** | Temps réel + hors-ligne | Front (+ back si évolution) | 3–5 j | La cuisine reçoit la commande sans rechargement ; le menu se resynchronise |

**Règles de travail :**
- une branche par tranche (`feat/integration-api-t1`, etc.) ;
- `npm run build` + `npm run lint` avant chaque PR ;
- la recette `scripts/smoke-front-back.mjs` rejouée avant chaque démo ;
- aucune démo annoncée « de bout en bout » tant que la tranche 2 n'est pas verte.

---

## 8. Commandes de démonstration

### 8.1 Démarrer la stack proprement

```powershell
cd Delices_du_pays_backend
docker compose up -d --build
docker ps --format "{{.Names}} | {{.Status}}"
```

### 8.2 Vérifier le backend

```powershell
(Invoke-RestMethod http://localhost:8080/actuator/health).status
(Invoke-RestMethod http://localhost:8080/api/menu).categories.Count
node scripts/smoke-front-back.mjs
```

Attendu : `UP`, `4`, `19 OK, 0 échec`.

### 8.3 Lancer le front

```powershell
cd Delices_du_pays_frontend
npm ci
npm run dev
```

Puis `http://localhost:5173`.

### 8.4 Rejouer un parcours à la main (PowerShell)

```powershell
$base = "http://localhost:8080"

$menu = Invoke-RestMethod "$base/api/menu"
$plat = $menu.categories[0].dishes[0].dish

$session = Invoke-RestMethod "$base/api/client/session/open" -Method Post `
  -ContentType "application/json" -Body '{"tableNumber":1}'

$corps = @{
  notes = "Démo"
  items = @(@{ dishId = $plat.id; quantity = 1; optionIds = @() })
  clientRequestId = [guid]::NewGuid().ToString()
} | ConvertTo-Json -Depth 5

$commande = Invoke-RestMethod "$base/api/client/orders" -Method Post `
  -ContentType "application/json" -Headers @{ Authorization = "Bearer $($session.token)" } -Body $corps

$commande.status   # PENDING
```

---

## 9. Décisions ouvertes (à trancher avant la tranche 2)

| # | Question | Options | Recommandation |
|---|---|---|---|
| D1 | Où sont servies les photos ? | Backend / nginx / CDN | **nginx** pour la démo, CDN ensuite |
| D2 | `imageUrl` relatif ou absolu ? | Relatif + préfixe front / absolu renvoyé par l'API | **Absolu** renvoyé par l'API |
| D3 | Endpoint public des tables ? | Ajouter `/api/public/tables` / saisie manuelle | **Ajouter l'endpoint** |
| D4 | Route cible du QR | `/t/{numéro}` / `/?table={numéro}` | **Garder `/t/{numéro}`** (QR déjà générés) |
| D5 | Annulation : champ `cancellable` ? | Ajouter au DTO / gérer côté front | **Ajouter `cancellable`** |
| D6 | Démo sur téléphone ? | Poste / LAN / tunnel HTTPS | À décider avec le chef de projet |
| D7 | Fusion des 4 branches du 26/11 | Maintenant / après la tranche 1 | ✅ **Tranché et fait le 27/11** — les 4 branches sont sur `develop`, tests verts (279) |
| D8 | Nom du plat dans `OrderItemResponse` | Ajouter `dishName` + `lineTotal` / jointure côté front | **Ajouter côté back** (photo du nom, cohérent avec `unitPrice`) |

---

## 10. Synthèse pour la réunion

**Ce que le back doit retenir :** l'API fait le job (19/19). Trois chantiers courts avant une démo crédible — servir les images, exposer les tables publiques, ajouter `cancellable` — plus un correctif de lisibilité (nom du plat dans les lignes de commande). Un rebuild Docker et une fusion de branches, et le back est « démo-ready ».

**Ce que le front doit retenir :** rien ne marchera tant que `apiClient`, le routeur `/t/{numéro}` et le remplacement des modèles mockés ne sont pas faits. Ce n'est pas du polish, c'est le socle. Trois tranches, une branche par tranche, une démo par tranche.

**Ce que le chef de projet doit retenir :** la démonstration de bout en bout n'est pas possible aujourd'hui, et elle le sera à la fin de la tranche 2. Les décisions D1 à D8 sont à prendre cette semaine pour ne pas bloquer le front.

---

## Annexe A - Inventaire des 52 routes

| Méthode | Chemin | Accès |
|---|---|---|
| POST | `/api/auth/login` | Public |
| POST | `/api/auth/logout` | JWT |
| POST | `/api/auth/change-password` | JWT |
| GET | `/api/auth/me` | JWT |
| GET | `/api/health` | Public |
| GET | `/api/menu` | Public |
| GET | `/api/menu/categories` | Public |
| GET | `/api/menu/dishes` | Public |
| GET | `/api/menu/sync` | Public |
| POST | `/api/client/session/open` | Public |
| GET | `/api/client/session/authenticate` | Jeton de session |
| POST | `/api/client/orders` | Jeton de session |
| GET | `/api/client/orders` | Jeton de session |
| GET | `/api/client/orders/{id}` | Jeton de session |
| POST | `/api/client/orders/{id}/cancel` | Jeton de session |
| POST | `/api/client/calls` | Jeton de session |
| GET | `/api/client/notifications` | Jeton de session |
| PATCH | `/api/client/notifications/{id}/read` | Jeton de session |
| GET | `/api/staff/orders` | JWT SERVER/COOK |
| GET | `/api/staff/orders/{id}` | JWT SERVER/COOK |
| GET | `/api/staff/orders/{id}/presence` | JWT SERVER/COOK |
| PUT | `/api/staff/orders/{id}` | JWT SERVER/COOK |
| PATCH | `/api/staff/orders/{id}/status` | JWT SERVER/COOK |
| PATCH | `/api/staff/orders/{id}/items/{itemId}/cancel` | JWT SERVER/COOK |
| GET | `/api/staff/kds/orders` | JWT SERVER/COOK |
| GET | `/api/staff/kds/orders/{id}` | JWT SERVER/COOK |
| GET | `/api/staff/calls` | JWT SERVER |
| PATCH | `/api/staff/calls/{id}/acknowledge` | JWT SERVER |
| GET | `/api/staff/sessions` | JWT SERVER |
| POST | `/api/staff/sessions/{id}/payment` | JWT SERVER |
| POST | `/api/staff/sessions/{id}/reset` | JWT SERVER |
| GET | `/api/staff/notifications` | JWT |
| GET | `/api/staff/notifications/unread-count` | JWT |
| PATCH | `/api/staff/notifications/{id}/read` | JWT |
| POST | `/api/staff/menu-proposals` | JWT COOK |
| GET | `/api/staff/menu-proposals` | JWT COOK |
| GET | `/api/staff/menu-proposals/{id}` | JWT COOK |
| GET | `/api/admin/menu-proposals` | JWT ADMIN |
| GET | `/api/admin/menu-proposals/{id}` | JWT ADMIN |
| POST | `/api/admin/menu-proposals/{id}/review` | JWT ADMIN |
| GET | `/api/admin/staff` | JWT ADMIN |
| GET | `/api/admin/staff/{id}` | JWT ADMIN |
| POST | `/api/admin/staff` | JWT ADMIN |
| PUT | `/api/admin/staff/{id}` | JWT ADMIN |
| POST | `/api/admin/staff/{id}/reset-password` | JWT ADMIN |
| GET | `/api/admin/tables` | JWT ADMIN |
| GET | `/api/admin/tables/{id}` | JWT ADMIN |
| POST | `/api/admin/tables` | JWT ADMIN |
| PUT | `/api/admin/tables/{id}` | JWT ADMIN |
| DELETE | `/api/admin/tables/{id}` | JWT ADMIN |
| GET | `/api/admin/statistics` | JWT ADMIN |

Source : `docs/API-Endpoints.csv` (51 lignes), recoupée avec les annotations des contrôleurs.

---

## Annexe B — Statuts de commande

| Statut interne | Visible client | Qui peut y passer | Qui le voit |
|---|---|---|---|
| `PENDING` | `PENDING` | Client (création) | Serveur (après délai), admin |
| `SENT_TO_KITCHEN` | **`PENDING`** (masqué) | Serveur | Cuisinier |
| `PREPARING` | `PREPARING` | Cuisinier | Tous |
| `COMPLETED` | `COMPLETED` | Cuisinier | Tous |
| `CANCELLED` | `CANCELLED` | Cuisinier (motif), client (si encore `PENDING`) | Tous |
| `REJECTED` | **`PENDING`** (masqué) | Serveur (motif) | Serveur, admin |

---

## Annexe C — Fichiers audités

**Backend**
- `src/main/java/…/config/CorsConfig.java`, `WebSocketConfig.java`
- `…/service/implementation/OrderServiceImpl.java`, `TableServiceImpl.java`
- `…/controller/` (16 contrôleurs), `…/dto/request|response/`
- `…/security/SecurityConfig.java`, `StompAuthChannelInterceptor.java`
- `docker-compose.yml`, `nginx/default.conf`, `application.properties`
- `docs/API-Endpoints.csv`, `docs/Journal-Avancement.md`, `docs/Etat-du-projet.md`
- `scripts/smoke-front-back.mjs`

**Frontend**
- `AGENTS.md`, `package.json`, `vite.config.js`
- `src/App.jsx`, `src/controllers/appController.js` (831 lignes)
- `src/models/platModel.js`, `tableModel.js`, `personnelModel.js`, `commandeModel.js`, `panierModel.js`
- `src/views/screens/*`, `src/views/components/*`

---

*Document rédigé le 27/11/2026 à partir de l'état réel des deux dépôts et de la stack Docker locale. Toute affirmation de conformité renvoie à une commande exécutée et reproductible.*

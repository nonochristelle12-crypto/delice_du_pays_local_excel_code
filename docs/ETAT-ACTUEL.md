# État actuel du projet — 27/11/2026

Ce document décrit **ce qui a réellement été fait et branché**, pour permettre
à une autre personne (ou une IA) de reprendre sans relire tout l'historique.
Il remplace, pour l'état courant, les documents d'audit listés en fin de page.

## 1. Résumé

L'application « Délices du Pays » est réunie dans **un seul dépôt** contenant :

- l'API Spring Boot (`Delices_du_pays_backend/`) ;
- la PWA React (`Delices_du_pays_frontend/`) ;
- la pile Docker complète (`docker-compose.yml`).

Le parcours client (QR → carte → commande → suivi → annulation) et les
**appels serveur** (client → personnel, avec acquittement) sont réels : ils
passent par l'API et MongoDB. Le reste de l'espace service (plan de salle,
commandes/encaissements, KDS) est encore simulé côté front.

## 2. Travail effectué

### Tranche 1 — Parcours client réel

- Ouverture de session par QR : `POST /api/client/session/open` sur
  `/t/{numéro}`, jeton opaque en `sessionStorage`.
- Reprise au rechargement : `GET /api/client/session/authenticate`, sans
  rouvrir de session.
- Carte réelle : `GET /api/menu`, avec repli sur le catalogue local si l'API
  est indisponible.
- Commandes : `POST /api/client/orders`, total recalculé côté serveur,
  suivi par polling 5 s, annulation `POST .../{id}/cancel`.
- Refus d'annulation (`409`) géré et mémorisé pour ne pas le répéter.
- Changement de table : même table = session conservée ; autre table = nouvelle
  session ouverte sur la table choisie (confirmation demandée).

### Tranche 2 — Personnel et appels serveur réels

- Connexion personnel : `POST /api/auth/login`, JWT en `sessionStorage`
  (`delices-personnel`), purge à expiration.
- Appel serveur côté client : `POST /api/client/calls`.
- Côté personnel : `GET /api/staff/calls` + `PATCH .../{id}/acknowledge`.
- **Rafraîchissement automatique toutes les 5 s** : plus besoin de recharger la
  page pour voir un nouvel appel (c'était le défaut corrigé).
- `ServerCallResponse` expose désormais `tableNumber` : le fil affiche
  « Table 03 » sans deviner l'UUID.
- Gestion des `409` : second appel de la même session, ou acquittement déjà
  effectué.

### Tranche 3 — Conteneurisation

- `Delices_du_pays_frontend/Dockerfile` : build Vite (Node 22) puis nginx 1.27.
- `Delices_du_pays_frontend/nginx.conf` : SPA (`try_files`), cache des assets,
  proxy `/api` et `/kds` vers `backend`, suppression de l'en-tête `Origin`.
- `docker-compose.yml` racine : MongoDB 7 + API + front, réseau `ldp-network`,
  healthchecks, volume Mongo.
- Front par défaut sur **http://localhost:8081** (`FRONTEND_PORT`).

### Tranche 4 — Dépôt unique et documentation

- Dépôt Git unique (historique neuf) : backend + front + Docker + docs.
- Dépôt distant : `https://github.com/nonochristelle12-crypto/delice_du_pays_local_excel_code`
- Documentation de reprise : ce fichier + les guides `docs/GUIDE-*.md`.

## 3. Décisions techniques et raisons

| Décision | Raison |
|---|---|
| API en URL **relative** (`VITE_API_URL` vide) | même origine partout : proxy Vite en dev, nginx en prod ; fonctionne depuis un téléphone |
| Le proxy **retire `Origin`** | le backend applique sa liste CORS et répond `403` sinon (IP locale, tunnel) |
| **Polling 5 s** au lieu de STOMP | mise en œuvre simple et fiable ; STOMP existe côté backend mais reste à brancher (tranche suivante) |
| **Un appel `PENDING` par session** | évite le spam ; plusieurs sessions d'une même table restent possibles (une par téléphone) |
| `tableNumber` ajouté au DTO d'appel | affichage lisible côté service sans exposer/jongler avec les UUID |
| Front dans **nginx** | sert le PWA et relaie l'API : aucune config CORS côté navigateur |
| Monorepo à **historique neuf** | les deux dépôts d'origine restent intacts ; l'équipe part d'une base unique |

## 4. Réel vs simulé

### Réel (API + MongoDB)

| Fonction | Endpoint(s) |
|---|---|
| Session client QR | `POST /api/client/session/open`, `GET /api/client/session/authenticate` |
| Carte | `GET /api/menu` |
| Commandes client | `POST/GET /api/client/orders`, `POST .../{id}/cancel` |
| Appel serveur (client) | `POST /api/client/calls` |
| Connexion personnel | `POST /api/auth/login` |
| Appels (personnel) | `GET /api/staff/calls`, `PATCH .../{id}/acknowledge` |

### Simulé ou non branché (front)

- Plan de salle (occupation, priorités) ;
- commandes et encaissements de l'espace service ;
- KDS / écran cuisine ;
- espace **Direction** (rôle Gérant) : gestion du menu et disponibilités,
  création/proposition de plat, accompagnements et suppléments, historique des
  livraisons. Écrans portés depuis `HAVN237/Delices_du_pays_frontend` et
  alimentés par des modèles locaux (`src/models/gestionMenuModel.js`,
  `creationPlatModel.js`, `accompagnementsModel.js`, `historiqueModel.js`) :
  aucune écriture ne remonte à l'API pour l'instant ;
- abonnement STOMP : le backend publie sur `/topic/staff/{userId}`,
  `/topic/client/session/{sessionId}`, `/topic/kds/orders/cook|server`, mais le
  front ne s'y abonne pas encore.

Conséquence assumée : les mises à jour arrivent avec **au plus 5 s de retard**.

## 5. Preuves de fonctionnement

- **Backend** : `279 tests, 0 échec` avec MongoDB joignable (commande dans
  `docs/GUIDE-TESTS.md`). Sans MongoDB, 12 tests de contexte échouent, les
  267 autres passent.
- **Front** : `npm run build` et `npm run lint` OK.
- **Conteneur** : image `delices-frontend` construite ; `GET /api/menu` → 200 et
  `/t/3` → 200 via nginx sur `:8081`.
- **Parcours navigateur (conteneur, :8081)** : session créée, appel serveur
  envoyé, appel visible côté serveur **sans rechargement** (badge 1, « Table
  03 »), acquittement `PATCH` → 200, carte retirée, zéro erreur console.
- **Clone neuf** : `git clone` puis build de l'image front (77,1 Mo) et
  `mvn package` backend (`BUILD SUCCESS`, jar 42,3 Mo) : le dépôt est autonome.

## 6. Limites connues

- Latence de 5 s (polling) au lieu du temps réel.
- Espace service partiellement simulé (voir §4).
- Aucun test automatisé côté front.
- `imageUrl` des plats renvoyé par l'API non servi (404) : le front utilise une
  image locale.
- `dev-dist/` est versionné par erreur : ne pas y travailler.
- Les 12 tests de contexte backend exigent un MongoDB accessible depuis le
  conteneur Maven.

## 7. Prochaines étapes recommandées

1. Abonnement STOMP côté front (appels personnel + suivi client) et suppression
   progressive du polling.
2. Branchement du KDS et des commandes/encaissements de l'espace service.
3. Tests front (Vitest + Testing Library) et CI GitHub Actions
   (backend `mvn test`, front `npm run build && npm run lint`).
4. Durcissement production : `JWT_SECRET`, mots de passe MongoDB,
   `APP_FRONTEND_BASE_URL`, HTTPS/reverse proxy.

## 8. Documents historiques

Ces fichiers du dossier backend décrivent l'**audit d'avant intégration** et
annoncent encore un front 100 % mocké. Ils restent utiles pour l'analyse
d'écart, mais ne décrivent plus l'état courant :

- `Delices_du_pays_backend/docs/Etat-du-projet.md`
- `Delices_du_pays_backend/docs/Journal-Avancement.md`
- `Delices_du_pays_backend/docs/Rapport-Integration-Front-Back.md`

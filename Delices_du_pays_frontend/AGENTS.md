# AGENTS.md — Delices_du_pays_frontend

App web front du restaurant **« Délices du Pays »** : React 19 + Vite 8 + PWA (Vite PWA / Workbox). Pas de TypeScript, pas de tests pour l'instant.

> Documentation du dépôt : `../AGENTS.md`, `../docs/ETAT-ACTUEL.md` et les
> guides `../docs/GUIDE-*.md` (démarrage, développement, tests).

## Commandes
- `npm run dev` — serveur de dev Vite (HMR)
- `npm run build` — build prod, génère aussi le SW + `dist/manifest.webmanifest`
- `npm run preview` — sert `dist/` en local (port 4173 si `--port 4173`)
- `npm run lint` — Oxlint (config `.oxlintrc.json`, règles react)
- Aucune vérif de types ni de test n'existe ; pour vérifier un changement, faire `npm run build` puis contrôler la page au navigateur.

## État du code
- Structure MVC appliquée (`src/models/`, `src/views/`, `src/controllers/`) : `appController.js` (hook) orchestre l'état ; les vues sont des composants de présentation purs.
- Écrans client : `table` (choix/QR), `accueil`, `menu`, `plat`, `commande`, `suivi` ; plus les écrans personnel (`ConnexionPersonnel`, `EspaceService`, `Kds`). Navigation par état dans le contrôleur (pas de router) avec `BottomNav` (5 onglets).
- Panier persisté en `localStorage` (`panierModel.js`, clé `delices-panier`). La commande est **réelle** : `POST /api/client/orders`, suivi par polling, annulation.
- Session client : jeton opaque en `sessionStorage` (`sessionClientModel.js`, clé `delices-session-client`), ouverte par `/t/{numéro}` (`routeModel.js`) puis **authentifiée** au rechargement, jamais rouverte.
- Commandes : `commandeModel.js` (cache brut `delices-commandes`, adaptateur, statuts, envoi/annulation) + `commandeController.js` (polling 5 s, 401 → retour au choix de table). Refus d'annulation (`409`) mémorisé en `sessionStorage` (`delices-annulations-refusees`).
- Données des plats : catalogue dynamique dans `src/models/platModel.js` (carte de démonstration en repli, puis carte réelle via `menuModel.js`). Exports : `getPlatsSignature`, `getGroupesMenu`, `getPlatById`, `filtrerPlats`, `formatPrix` (ce dernier est dans `panierModel.js`).
- Options de plats : `optionsModel.js` (préférences par plat) ; les `optionIds` entrent dans la signature de ligne du panier et leur supplément dans le total local (aligné sur `unitPrice` serveur).
- Authentification du personnel : **API réelle** (`POST /api/auth/login`) via `personnelModel.js` ; JWT en `sessionStorage`, purge à `expiresAt`.
- Typographie : Playfair Display (titres, `--font-title`) et Plus Jakarta Sans (corps, `--font-body`), **auto-hébergées** dans `public/fonts/` ; `@font-face` générés dans `src/styles/fonts.css`, importé par `src/main.jsx`. Aucun `<link>` Google Fonts dans `index.html`.

## API backend (intégration locale)

- Client HTTP unique : `src/models/apiClient.js` (`requeteApi`, `get`, `post`, `patch`, `ErreurApi`). Aucune URL d'API en dur dans les vues/contrôleurs.
- URL de base : `VITE_API_URL`, **vide par défaut** → appels relatifs (`/api/...`). Vite relaie vers `http://localhost:8080` en dev et en preview (`server.proxy` / `preview.proxy` dans `vite.config.js`), nginx en production. Ne pas remettre `http://localhost:8080` : depuis un téléphone, `localhost` désigne le téléphone (symptôme « Vérifiez que le backend est démarré »).
- Le proxy Vite **retire l'en-tête `Origin`** avant de relayer : le backend applique sa propre liste CORS et répond `403` pour une origine inconnue (IP locale, tunnel). En production, nginx doit faire de même (`proxy_set_header Origin "";`) ou l'origine déployée doit figurer dans `APP_CORS_ALLOWED_ORIGINS`.
- `src/models/menuModel.js` charge `GET /api/menu`, aplatit `dishes[].dish` + `dishes[].options`, reconstruit les catégories/groupes et remplace le catalogue. En cas d'échec réseau, la carte de démonstration reste affichée (toast d'avertissement).
- Le service worker met `/api/**` et `/kds/**` en `NetworkOnly` : ne jamais les remettre en cache.
- Photos de plats : `imageUrl` du backend n'est pas encore servi (404) ; le front utilise une image locale cohérente en attendant.
- Tranche 2 branchée : session QR `/t/{numéro}` (`session/open`, `session/authenticate`), commandes (`POST/GET /api/client/orders`, `POST .../{id}/cancel`), appel serveur (`POST /api/client/calls`). Les appels **côté personnel** sont réels aussi : `GET /api/staff/calls` + `PATCH /api/staff/calls/{id}/acknowledge`, rafraîchis toutes les 5 s dans `serviceController.js` (pas de rechargement nécessaire). Le canal STOMP (`/topic/staff/...`, `/topic/kds/...`) reste à brancher (tranche 3).
- `ServerCallResponse` expose `tableNumber` (ajouté côté backend) : le fil du service peut afficher « Table 03 » sans deviner l'identifiant UUID. Un seul appel `PENDING` par **session** ; plusieurs sessions d'une même table peuvent donc produire plusieurs appels dans le fil.
- Statuts client : `PENDING`, `PREPARING`, `COMPLETED`, `CANCELLED` ; le backend renvoie `SENT_TO_KITCHEN`/`REJECTED` comme `PENDING` et n'expose pas encore `cancellable` (d'où la gestion du `409`).

## Architecture — MVC (obligatoire)
Toute évolution du code doit suivre **MVC** :
- `src/models/` — données, état, appels API (plats, panier, commandes…) : aucun JSX.
- `src/views/` — composants purs de présentation (props/events, pas de logique métier).
- `src/controllers/` — orchestration (handlers, logique métier) qui connecte modèles et vues.
- Point d'entrée reste `src/main.jsx` → `App.jsx` (composition d'objets, pas de logique dans main.jsx).
- Exemples de nommage : `platModel.js`, `PlatCard.jsx`, `panierController.js`, `MenuView.jsx`.
- Les composants React = **V**, la logique de `useState`/`useEffect` côté modèle/contrôleur — éviter le `useState` dispersé qui mélange les couches.
- Charte graphique : respecter `palette-les-delices-du-pays.md` (variables CSS dans `src/index.css` / `src/App.css`).

## PWA — ce qui n'est pas évident
- `vite-plugin-pwa` (`vite.config.js`) : `registerType: 'autoUpdate'`, **`devOptions.enabled: false`** → aucun SW en dev (il précachait `index.html` avec une révision figée et servait ensuite une page périmée). Le PWA, l'offline et le push se testent avec `npm run build && npm run preview`.
- Docker : `Dockerfile` (node 22 → nginx 1.27) + `nginx.conf` (SPA, cache, proxy `/api` et `/kds`, `Origin` retiré). La pile complète se lance depuis la racine du dépôt (`docker-compose.yml`), front sur `http://localhost:8081` par défaut.
- Le manifest est généré au build en `manifest.webmanifest` (pas `manifest.json`) ; ne pas le rééditer à la main.
- Après un rebuild, le navigateur peut servir **l'ancien** SW/cache : réenregistrer/vider (`DevTools → Application → Service Workers` ou `navigator.serviceWorker.getRegistrations().then(rs => rs.map(r => r.unregister()))`) puis recharger. En dev, `src/main.jsx` désenregistre automatiquement tout SW résiduel et vide les caches `workbox-*`.
- **`dev-dist/` est commité** par erreur de conception (généré par l'ancien `devOptions.enabled: true`) : plus régénéré, ne pas y travailler ni y ajouter de fichiers.
- Icônes PWA : PNG 192/512, maskable 512 et apple-touch générés depuis `src/assets/Gold_logo_on_black_d35a2bfe.jpg` (les SVG historiques restent dans `public/icons/` mais ne sont plus référencés).
- `registerSW({ immediate: true })` dans `src/main.jsx` ne doit pas être supprimé.
- Polices : tout est local (`public/fonts/`, ~485 Ko). Material Symbols est sous-ensemblé aux icônes de `src/` (~95 Ko au lieu de ~3,9 Mo) par `scripts/generer-polices.ps1`. **Après avoir ajouté une icône**, relancer ce script, sinon elle s'affiche en texte (`notifications_off`). Les polices sont précachées par le SW, donc l'app reste lisible hors ligne.
- Ne jamais réintroduire de `<link>` vers `fonts.googleapis.com`/`fonts.gstatic.com` : un CDN bloqué retarde le premier rendu et casse les icônes (symptôme historique « la page met trop de temps à charger »).

## Conventions & pièges
- Langue de l'UI : français. Accents UTF-8 (`Délices du Pays`) — éviter de réécrire en ASCII ou en `&eacute;`.
- Couleurs : `#C9A227` (or royal), `#E3C878` (or champagne), `#B8860B` (ombre), `#1C1E24` (minuit), `#F8F4EA` (ivoire), chocolat `#2B1A12` (fonds) — voir `palette-les-delices-du-pays.md`. Variables CSS à utiliser : `--gold`, `--gold-light`, `--gold-dark`, `--chocolat`, `--bg`, `--surface-warm`, `--ink` (définies dans `src/index.css`).
- npm sur ce poste est très lent (installations longues) : privilégier `npm ci`/existant, éviter les `npm install` superficiels ; erreurs du type « native binding invalid » → supprimer `node_modules` + `package-lock.json` et réinstaller proprement.
- Le menu, l'authentification du personnel, la session client, les commandes et l'appel serveur passent par l'API réelle ; le KDS et le STOMP restent mockés. Tout nouvel appel réseau doit passer par `src/models/apiClient.js` (jamais de `fetch` direct dans une vue ou un contrôleur).
- Git : l'init React + PWA est déjà commitée (`git log`) ; `node_modules/` et `dist/` sont ignorés. Seul `dev-dist/` est commité par erreur — ne pas y toucher.

## Vérification avant de dire "terminé"
1. `npm run build` et `npm run lint` passent (erreur SW ou manifest = blocage ; warnings `dev-dist/` tolérés).
2. Backend démarré (`http://localhost:8080/actuator/health` → `UP`), puis ouvrir `npm run dev` : la carte réelle s'affiche (15 plats, 4 catégories) et la connexion personnel renvoie un JWT.
3. Ouvrir le résultat (`npm run preview` ou navigateur) : page affichée, **pas d'erreur console** et **aucune requête vers un CDN externe** (polices servies depuis `/fonts/`), SW enregistré.
4. Si la vue a changé, vérifier l'absence de chevrons/textes invisibles liés au mode `color-scheme` (le projet est en mode clair forcé — pas de `prefers-color-scheme: dark` pour l'instant).
5. Parcours client : ouvrir `/t/3`, commander (avec une option payante), vérifier le ticket en `Suivi`, l'annulation, le rechargement (session reprise, pas de nouvelle session) et l'appel serveur.

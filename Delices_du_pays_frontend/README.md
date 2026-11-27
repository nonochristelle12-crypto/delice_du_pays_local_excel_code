# Délices du Pays — Frontend

Application web **React + Vite + PWA** pour le restaurant *Délices du Pays*.

## Fonctionnalités
- UI React 19
- PWA installable (service worker auto-update) via `vite-plugin-pwa` / Workbox
- Fonctionnement hors ligne avec cache des assets et des images
- Carte réelle chargée depuis l'API (`GET /api/menu`), avec repli local si le backend est indisponible
- Connexion du personnel authentifiée par l'API (`POST /api/auth/login`, JWT)
- Session client par QR code (`/t/{numéro}`), commande réelle et suivi en direct
- Panier local persistant, options payantes comprises dans le total
- Appels serveur réels : le client appelle, l'espace service les voit sans rechargement
- Détection de la connexion (En ligne / Hors ligne)

## Parcours client (tranche 2)
1. Scanner le QR de la table ouvre `/t/{numéro}` : une session anonyme est créée
   (`POST /api/client/session/open`) et reprise au rechargement
   (`GET /api/client/session/authenticate`) — elle n'est jamais rouverte.
2. Le panier reste en `localStorage` ; l'envoi passe par
   `POST /api/client/orders` (le serveur recalcule le total).
3. L'écran Suivi interroge `GET /api/client/orders` toutes les 5 s tant qu'une
   commande est active, et permet l'annulation tant que le statut est `PENDING`
   (`POST /api/client/orders/{id}/cancel`).
4. « Appeler serveur » envoie `POST /api/client/calls`.
5. Après 60 min d'inactivité (ou une fermeture par le personnel), le `401`
   ramène au choix de table sans perdre le panier.

> Le backend masque encore `SENT_TO_KITCHEN` en `PENDING` côté client et
> n'expose pas `cancellable` : un refus d'annulation (`409`) masque localement
> le bouton pour la commande concernée.

## Espace service — appels serveur
Une fois connecté en **serveur**, l'espace service charge
`GET /api/staff/calls` puis rafraîchit la liste **toutes les 5 s**. Un nouvel
appel apparaît donc sans recharger la page. « Marquer comme vu » envoie
`PATCH /api/staff/calls/{id}/acknowledge` et notifie le client.

- Le backend limite à **un appel en attente par session client** : un second
  appel de la même session renvoie `409` (le front l'affiche clairement).
- Comme chaque ouverture de `/t/{n}` crée une nouvelle session, plusieurs
  sessions de la même table peuvent chacune avoir un appel en attente : le fil
  les affiche séparément (du plus ancien au plus récent).
- Le rafraîchissement est un **polling** ; le canal temps réel STOMP
  (`/topic/staff/...`) reste à brancher (tranche 3).

## Lancer en local
Le backend Spring Boot doit être démarré sur `http://localhost:8080`.

```bash
cp .env.example .env.local   # laisser VITE_API_URL vide
npm ci
npm run dev
```

Le front appelle l'API **en relatif** (`/api/...`) : Vite relaie vers le
backend (`server.proxy` dans `vite.config.js`). Conséquences :

- aucun problème de CORS, même en ouvrant l'app depuis un téléphone (IP locale
  ou tunnel HTTPS) ;
- `VITE_API_URL` ne sert qu'à pointer vers un backend sur une autre origine.

## Depuis un téléphone
```bash
npm run dev -- --host        # expose le serveur sur le réseau local
```
Ouvrir ensuite `http://<IP-du-PC>:5173/t/3`. Un tunnel HTTPS (`.lhr.life`) est
déjà autorisé dans `vite.config.js` (`allowedHosts`).

## Build de production
```bash
npm run build
npm run preview
```

`npm run preview` (port 4173) utilise le même proxy : l'API fonctionne sans
toucher au CORS du backend.

### Docker
Le front a son propre `Dockerfile` (build Vite → nginx) et `nginx.conf` :
nginx sert le PWA, relaie `/api` et `/kds` vers le service `backend` et retire
l'en-tête `Origin`. Depuis la racine du dépôt :

```bash
docker compose up -d --build
# http://localhost:8081/t/3
```

Seul, sans la pile complète :

```bash
docker build -t delices-frontend .
docker run --rm -p 8081:80 --network delices-du-pays_ldp-network delices-frontend
```

## Polices (auto-hébergées)
Aucun appel à Google Fonts au chargement : Playfair Display, Plus Jakarta Sans
et Material Symbols sont servis depuis `public/fonts/`, avec les `@font-face`
dans `src/styles/fonts.css` (importé par `src/main.jsx`).

- Material Symbols est **sous-ensemblé** aux icônes réellement utilisées
  (~95 Ko au lieu de ~3,9 Mo).
- Après l'ajout d'une icône, relancer :
  ```powershell
  powershell -NoProfile -ExecutionPolicy Bypass -File scripts/generer-polices.ps1
  ```
  Sans cela, la nouvelle icône s'afficherait en toutes lettres
  (`notifications_off` au lieu du glyphe).
- Ne pas remettre de `<link>` vers `fonts.googleapis.com` dans `index.html` :
  un CDN lent ou bloqué retarde l'affichage et casse les icônes hors ligne.

## PWA
Le service worker est enregistré automatiquement par `vite-plugin-pwa` (workbox)
**en production** (`npm run build && npm run preview`, ou déploiement). Il est
volontairement désactivé en dev (`devOptions.enabled: false`) : le SW de dev
servait une `index.html` périmée (anciennes polices, anciens styles) sans se
mettre à jour.
Le manifest est généré automatiquement au build (`manifest.webmanifest`).

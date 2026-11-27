# Guide de démarrage

## Prérequis

- **Docker Desktop** (avec Docker Compose) pour l'option recommandée.
- **Node.js 22+** uniquement si vous développez le front hors Docker.
- Rien d'autre : le backend est compilé dans son image (Maven fourni).

## Option A — Pile complète Docker (recommandé)

```bash
git clone https://github.com/nonochristelle12-crypto/delice_du_pays_local_excel_code.git
cd delice_du_pays_local_excel_code
cp .env.example .env          # facultatif : les valeurs par défaut suffisent
docker compose up -d --build
```

| Service | URL |
|---|---|
| Application (client + personnel) | http://localhost:8081 |
| Table 3 (QR) | http://localhost:8081/t/3 |
| API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| MongoDB | localhost:27017 |

Comptes du personnel :

- `serveur1@lesdelicesdupays.cm`
- `cuisinier1@lesdelicesdupays.cm`
- mot de passe : `Delices2026!`

### Données de démonstration

Le jeu de données (tables 1–9, carte, comptes) est optionnel :

```bash
APP_FIXTURES_ENABLED=true APP_FIXTURES_RESET=true docker compose up -d
```

`RESET=true` réinitialise les données à chaque démarrage : à n'utiliser qu'en
local.

### Commandes utiles

```bash
docker compose ps                 # état des services
docker compose logs -f backend    # logs API
docker compose logs -f frontend   # logs nginx
docker compose up -d --build      # reconstruire après un changement de code
docker compose down               # arrêter (conserve les données)
docker compose down -v            # arrêter ET supprimer le volume MongoDB
```

### Changer les ports

Dans `.env` :

```bash
FRONTEND_PORT=80
BACKEND_PORT=8080
MONGO_PORT=27017
```

Puis `docker compose up -d`.

## Option B — Développement (front hors Docker)

```bash
# Terminal 1 — backend + MongoDB (dossier backend)
cd Delices_du_pays_backend
docker compose up -d

# Terminal 2 — front
cd Delices_du_pays_frontend
npm ci
npm run dev        # http://localhost:5173
```

Vite relaie `/api` et `/kds` vers `http://localhost:8080` et retire l'en-tête
`Origin`. `VITE_API_URL` doit rester **vide**.

Pour tester le build de production en local :

```bash
npm run build
npm run preview    # http://localhost:4173
```

Le service worker n'est **pas** actif en dev (`devOptions.enabled: false`) :
l'offline et le PWA se testent avec `build` + `preview`.

## Depuis un téléphone (réseau local)

- En dev : `npm run dev -- --host`, puis `http://<IP-du-PC>:5173/t/3`.
- En Docker : `http://<IP-du-PC>:8081/t/3`.

Le téléphone et le PC doivent être sur le même réseau. Si l'API répond `403`,
c'est un problème d'`Origin` : le proxy doit retirer l'en-tête (c'est déjà le
cas dans `vite.config.js` et `nginx.conf`).

## Dépannage

| Symptôme | Cause probable | Solution |
|---|---|---|
| `403` sur `/api/...` | `Origin` transmis au backend | passer par le proxy (Vite/nginx) ou ajouter l'origine à `APP_CORS_ALLOWED_ORIGINS` |
| Page blanche / ancienne version | service worker ou cache navigateur | vider le cache, désenregistrer le SW, recharger |
| `port is already allocated` | ancienne pile encore lancée | `docker compose down` dans l'ancien dossier, puis relancer |
| `npm ci` très lent / erreur de binding natif | poste Windows lent | supprimer `node_modules` + `package-lock.json`, réinstaller |
| API `DOWN` | MongoDB pas prêt | attendre le healthcheck, `docker compose logs mongodb` |
| Tests backend en échec sur le contexte | MongoDB injoignable depuis Maven | voir `docs/GUIDE-TESTS.md` |
| Polices/icônes cassées hors ligne | police non précachée | relancer `npm run build` (les polices sont dans `public/fonts/`) |

## Vérification rapide

```bash
curl http://localhost:8080/actuator/health          # {"status":"UP"}
curl -o NUL -w "%{http_code}" http://localhost:8081/api/menu
curl -o NUL -w "%{http_code}" http://localhost:8081/t/3
```

Attendu : `200` et `200`.

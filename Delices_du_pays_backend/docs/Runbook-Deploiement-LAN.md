# Runbook — Déploiement LAN sur le Mini-PC

Cible : Ubuntu Server 22.04 LTS, Docker, réseau Wifi du restaurant. Ce document couvre l'installation,
les vérifications, les sauvegardes et le dépannage. Il ne remplace pas la formation du personnel.

> **État réel au 22/11/2026** : le backend, MongoDB et le reverse proxy Nginx sont opérationnels.
> Le frontend React PWA n'est pas encore dans ce dépôt : l'installation PWA sur tablette (section 6)
> sera applicable dès qu'il sera livré.

## 1. Matériel et réseau

| Élément | Exigence |
|---|---|
| Mini-PC | Intel i5 10e gén. ou mieux, 16 Go RAM, SSD 256 Go |
| Réseau | Box/routeur Wifi dédié, IP fixe pour le Mini-PC (bail statique DHCP) |
| Énergie | Onduleur 650–1000 VA pour le Mini-PC + routeur |
| Tablettes | 2 tablettes Android 10" pour la cuisine et le service |

Noter l'adresse IP fixe choisie, par exemple `192.168.1.50`. Toutes les tablettes et le Wifi client
doivent pouvoir joindre cette adresse.

## 2. Installer Ubuntu et Docker

```bash
sudo apt update && sudo apt upgrade -y
sudo apt install -y git curl ca-certificates
# Docker officiel
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker "$USER"   # se reconnecter ensuite
docker --version && docker compose version
```

## 3. Récupérer le projet et configurer l'environnement

```bash
git clone https://github.com/HAVN237/Delices_du_pays_backend.git
cd Delices_du_pays_backend
cp .env.example .env
nano .env
```

Variables à renseigner **avant** la première mise en production :

| Variable | Valeur recommandée |
|---|---|
| `MONGO_ROOT_PASSWORD` | mot de passe long et unique |
| `JWT_SECRET` | chaîne aléatoire de 32 caractères minimum (`openssl rand -base64 48`) |
| `APP_SECURITY_ENABLED` | `true` |
| `APP_FIXTURES_ENABLED` | `false` après la première initialisation |
| `APP_CORS_ALLOWED_ORIGINS` | adresse réelle de la PWA, ex. `http://192.168.1.50` |
| `HTTP_PORT` / `BACKEND_PORT` / `MONGO_PORT` | ports libres sur le Mini-PC |

> Ne jamais exposer `MONGO_PORT` sur Internet. En production locale, le port MongoDB peut même être
> retiré du `docker-compose.yml` (accès uniquement par le réseau Docker interne).

## 4. Démarrer et vérifier

```bash
docker compose up -d --build
docker compose ps                      # mongodb, backend et nginx doivent être healthy
curl -fsS http://localhost/api/health  # {"status":"UP"}
```

Première initialisation des données (une seule fois).

Les défauts du dépôt sont **sûrs** : `APP_SECURITY_ENABLED=true` et `APP_FIXTURES_ENABLED=false`.
Sur une base vide, aucun compte n'existe encore : il faut donc un amorçage temporaire.

```bash
# 1) Amorçage : fixtures ON, sécurité OFF (le temps de créer les comptes)
APP_FIXTURES_ENABLED=true APP_SECURITY_ENABLED=false docker compose up -d --force-recreate backend
curl -fsS http://localhost/api/menu      # le menu doit être chargé

# 2) Retour au mode sûr : fixtures OFF, sécurité ON
APP_FIXTURES_ENABLED=false APP_SECURITY_ENABLED=true docker compose up -d --force-recreate backend
```

Créer ensuite les comptes réels (admin) et **changer tous les mots de passe de démonstration**.

> Le `.env` d'un poste de développement peut garder `APP_SECURITY_ENABLED=false` et
> `APP_FIXTURES_ENABLED=true` pour la démo et les smokes : ce fichier est ignoré par Git et ne doit
> jamais être copié sur le Mini-PC de production.

## 5. Vérifications de recette

```bash
# Fonctionnel (santé, sync menu, idempotence, notifications)
node scripts/smoke-sprint3.mjs

# Sécurité STOMP (nécessite APP_SECURITY_ENABLED=true et une base déjà peuplée)
node scripts/smoke-stomp-auth.mjs

# Charge : 20 commandes sans perte
node scripts/load-test-orders.mjs
# Variante littérale du cahier des charges (20 commandes en ~2 min)
node scripts/load-test-orders.mjs --interval=6000

# Virtual Threads (CDC v4 §4.1) : les requêtes sont servies par des threads "tomcat-handler-N"
curl -fsS http://localhost/api/menu > /dev/null
docker compose logs backend | grep -m1 "tomcat-handler-"
```

Résultats attendus : `20/20` commandes persistées, p95 < 1 s, 5/5 vérifications de sécurité,
et une ligne de log `[omcat-handler-N]` (un pool classique afficherait `http-nio-8080-exec-N`).

## 6. Accès client et installation PWA

1. Sur chaque table, générer un QR code pointant vers l'URL de la PWA avec le numéro de table, par
   exemple `http://192.168.1.50/?table=12`. Le frontend doit lire ce paramètre et appeler
   `POST /api/client/session/open`.
2. Sur les tablettes personnel, ouvrir l'URL dans Chrome puis « Ajouter à l'écran d'accueil ».
3. Pour que l'installation PWA et le service worker fonctionnent hors `localhost`, servir la PWA en
   **HTTPS** (certificat auto-signé accepté sur le réseau local, ou reverse proxy TLS). Sans HTTPS,
   Chrome n'active pas le mode installé ni le cache applicatif complet.

## 7. Sauvegarde et restauration MongoDB

Sauvegarde manuelle :

```bash
./scripts/backup-mongo.sh
# Windows : .\scripts\backup-mongo.ps1
```

Planifier une sauvegarde quotidienne à 23 h 30 (cron) :

```cron
30 23 * * * cd /opt/Delices_du_pays_backend && ./scripts/backup-mongo.sh >> /var/log/ldp-backup.log 2>&1
```

Restauration (arrêter le backend d'abord) :

```bash
docker compose stop backend
docker exec -i delices_du_pays_backend-mongodb-1 \
  mongorestore --username admin --password "$MONGO_ROOT_PASSWORD" --authenticationDatabase admin \
  --archive < backups/ldp-AAAAMMJJ-HHMMSS.archive --gzip
docker compose start backend
```

Tester une restauration au moins une fois avant l'ouverture.

## 8. Checklist sécurité avant ouverture

- [ ] `APP_SECURITY_ENABLED=true`
- [ ] `APP_FIXTURES_ENABLED=false`
- [ ] `JWT_SECRET` et `MONGO_ROOT_PASSWORD` changés
- [ ] mots de passe `Delices2026!` réinitialisés pour tous les comptes
- [ ] `APP_CORS_ALLOWED_ORIGINS` limité à l'adresse de la PWA
- [ ] port MongoDB non exposé au réseau client
- [ ] `scripts/smoke-stomp-auth.mjs` : 5/5
- [ ] sauvegarde restaurée avec succès

## 9. Dépannage

| Symptôme | Cause probable | Action |
|---|---|---|
| `port is already allocated` | port déjà utilisé | changer `HTTP_PORT`/`BACKEND_PORT` dans `.env` |
| backend `unhealthy` | MongoDB pas prêt ou secret invalide | `docker compose logs backend` ; vérifier `JWT_SECRET` (≥ 32 caractères) |
| health UP mais 401 partout | sécurité activée sans JWT | se connecter via `/api/auth/login` |
| notifications absentes | mauvais jeton ou mauvaise destination | vérifier `Authorization` sur `CONNECT` et l'id dans `/topic/...` |
| PWA non installable | pas de HTTPS | mettre en place TLS sur Nginx |
| données de démo en production | `APP_FIXTURES_ENABLED=true` | repasser à `false` et recréer le backend |

Journaux utiles :

```bash
docker compose logs -f backend
docker compose logs -f mongodb
docker compose logs -f nginx
```

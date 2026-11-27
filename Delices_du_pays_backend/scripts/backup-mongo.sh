#!/usr/bin/env sh
# Sauvegarde MongoDB (service "mongodb" de docker compose) — Linux / macOS / WSL
# Usage : sh scripts/backup-mongo.sh
set -eu

ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
cd "$ROOT"

STAMP="$(date +%Y%m%d-%H%M%S)"
DIR="$ROOT/mongo-backup/$STAMP"
mkdir -p "$DIR"

# Les identifiants sont lus dans le conteneur : ils ne transitent pas par la ligne de commande
docker compose exec -T mongodb sh -c 'mongodump --username "$MONGO_INITDB_ROOT_USERNAME" --password "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin --out /tmp/backup'
docker compose cp mongodb:/tmp/backup "$DIR/dump"
docker compose exec -T mongodb rm -rf /tmp/backup

echo "Sauvegarde : $DIR"

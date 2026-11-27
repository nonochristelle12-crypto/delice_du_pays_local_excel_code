# Sauvegarde MongoDB (service "mongodb" de docker compose)
# Usage : powershell -ExecutionPolicy Bypass -File scripts\backup-mongo.ps1
$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
Push-Location $root
try {
    $stamp = Get-Date -Format "yyyyMMdd-HHmmss"
    $dir = Join-Path $root "mongo-backup\$stamp"
    New-Item -ItemType Directory -Force -Path $dir | Out-Null

    # Les identifiants sont lus dans le conteneur : ils ne transitent pas par la ligne de commande
    docker compose exec -T mongodb sh -c 'mongodump --username "$MONGO_INITDB_ROOT_USERNAME" --password "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin --out /tmp/backup'
    if ($LASTEXITCODE -ne 0) { throw "mongodump a echoue" }

    docker compose cp mongodb:/tmp/backup "$dir\dump"
    if ($LASTEXITCODE -ne 0) { throw "copie du dump echouee" }

    docker compose exec -T mongodb rm -rf /tmp/backup
    Write-Host "Sauvegarde : $dir" -ForegroundColor Green
} finally {
    Pop-Location
}

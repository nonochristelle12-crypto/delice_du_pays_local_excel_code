# Guide des tests

## 1. Backend — 279 tests

Stack : JUnit 5, Mockito, MockMvc, Spring Boot Test.

### Sans MongoDB

```bash
cd Delices_du_pays_backend
./mvnw test            # Windows : .\mvnw.cmd test
```

Résultat attendu : **267 tests verts**, 12 erreurs uniquement dans les tests de
contexte (`BackendApplicationTests`, `RepositoryIntegrationTests`,
`OpenApiDocumentationTest`, `VirtualThreadsTest`) car ils démarrent
l'application et cherchent MongoDB sur `localhost:27017`.

### Avec MongoDB (résultat complet : 279/279)

La pile Docker doit tourner et publier le port 27017. Depuis le dossier
`Delices_du_pays_backend` :

```bash
docker run --rm \
  -e TEST_MONGODB_URI="mongodb://admin:lesdelices2026@host.docker.internal:27017/delices_du_pays_test?authSource=admin" \
  -v "$PWD:/app" -v ldp_m2_test:/root/.m2 -w /app \
  maven:3.9-eclipse-temurin-21 mvn -B test
```

Sous Linux, ajouter `--add-host=host.docker.internal:host-gateway`.
Sous PowerShell, `$PWD` fonctionne ; sous cmd.exe, remplacer par `%cd%`.

Les tests écrivent dans `delices_du_pays_test`, une base séparée : les données
de l'application ne sont pas touchées.

### Lancer une classe ou une méthode

```bash
./mvnw test -Dtest=ServerCallServiceImplTest
./mvnw test -Dtest=ServerCallControllerTest#appelAcquitteRenvoie409
```

### Ce que couvrent les tests

- services : commandes, appels, menu, personnel, statistiques, notifications,
  QR, authentification ;
- contrôleurs : tous les endpoints (MockMvc), codes `400/401/403/404/409` ;
- sécurité : JWT, résolution des rôles, authentification STOMP ;
- intégration : repositories MongoDB, contraintes d'unicité ;
- contexte : démarrage complet, OpenAPI, threads virtuels.

## 2. Frontend — pas de test unitaire

Il n'existe pas encore de tests automatisés côté front. La vérification est :

```bash
cd Delices_du_pays_frontend
npm ci
npm run build      # build + PWA + manifest
npm run lint       # Oxlint
```

Attendu : build sans erreur, lint sans erreur (les avertissements sur
`dev-dist/` sont tolérés).

## 3. Recette manuelle (navigateur)

À faire après tout changement visible. Backend démarré, front sur
`http://localhost:8081` (Docker) ou `http://localhost:5173` (dev).

1. **Session QR** : ouvrir `/t/3`. La session se crée, l'URL reste `/t/3`.
2. **Carte** : 15 plats, 4 catégories, images locales.
3. **Commande** : ajouter un plat avec une option payante ; le total inclut le
   supplément.
4. **Envoi** : la commande apparaît dans « Suivi » en `PENDING`.
5. **Rechargement** : la session est reprise (pas de nouvelle session), la
   commande est toujours là.
6. **Annulation** : annuler une commande `PENDING` fonctionne ; une commande
   déjà traitée renvoie `409` et le message est affiché.
7. **Appel serveur** : bouton « Appeler serveur » → toast de confirmation. Un
   second appel immédiat renvoie `409` (« déjà appelé »).
8. **Côté personnel** : se connecter avec `serveur1@…` / `Delices2026!` ;
   l'appel apparaît **sans recharger** en moins de 5 s, avec « Table 03 ».
9. **Acquittement** : « Répondre » → `PATCH .../acknowledge` → l'appel disparaît.
10. **Console** : aucune erreur ; aucune requête vers un CDN externe.

## 4. Vérifier les conteneurs

```bash
docker compose ps
curl http://localhost:8080/actuator/health
curl -o NUL -w "%{http_code}" http://localhost:8081/api/menu
curl -o NUL -w "%{http_code}" http://localhost:8081/t/3
```

Attendu : services `healthy`, `{"status":"UP"}`, `200`, `200`.

## 5. Intégration continue (suggérée)

Un workflow GitHub Actions minimal peut lancer :

```yaml
jobs:
  backend:
    runs-on: ubuntu-latest
    services:
      mongo:
        image: mongo:7.0
        env:
          MONGO_INITDB_ROOT_USERNAME: admin
          MONGO_INITDB_ROOT_PASSWORD: lesdelices2026
        ports: ["27017:27017"]
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: "21" }
      - run: cd Delices_du_pays_backend && ./mvnw -B test
        env:
          TEST_MONGODB_URI: mongodb://admin:lesdelices2026@localhost:27017/delices_du_pays_test?authSource=admin

  frontend:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with: { node-version: "22" }
      - run: cd Delices_du_pays_frontend && npm ci && npm run build && npm run lint
```

## 6. Scripts de recette existants

Le dossier `Delices_du_pays_backend/scripts/` contient des scripts Node de
recette (`smoke-sprint3.mjs`, `smoke-stomp-auth.mjs`, `smoke-front-back.mjs`).
Ils datent de l'audit et ciblent l'ancienne pile : les lire avant usage, et
privilégier la recette manuelle ci-dessus pour l'état actuel.

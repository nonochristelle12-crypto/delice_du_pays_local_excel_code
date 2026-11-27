# Sprint 3 — Temps réel & PWA hors-ligne

**Période prévue (cahier des charges)** : J14 → J17 · **Charge estimée** : 35–45 h
**Objectif** : notifications instantanées (STOMP) et continuité de service en cas de micro-coupure Wifi (IndexedDB + file de synchronisation).

> **Honnêteté sur l'état réel** : le backend du Sprint 3 est implémenté et couvert par des tests unitaires.
> Le frontend React PWA n'est **pas présent dans ce dépôt** : les tickets `FE-*` sont donc spécifiés mais
> **non démarrés**. Aucun ticket n'est marqué « Done » sans code + test correspondant.

## Légende des statuts

| Statut | Signification |
|---|---|
| ✅ Done | Code fusionné + tests verts + smoke test sur la stack Docker |
| 🟡 En cours | Code écrit, validation partielle |
| ⬜ À faire | Spécifié, pas commencé |
| ⛔ Bloqué | Dépendance externe manquante (dépôt frontend, matériel…) |

---

## Epic DDP-30 — Notifications temps réel (STOMP)

### DDP-31 · Backend — Socle STOMP, destinations et authentification
**Statut** : ✅ Done · **Estimation** : 5 h · **Réalisé** : 5 h
- Endpoint SockJS `/kds` + broker `/topic` (couvre KDS, staff et client).
- Destinations ajoutées : `/topic/staff/{userId}` et `/topic/client/session/{sessionId}`.
- **Correction issue du smoke test** : le broker était limité à `/topic/kds`, donc les nouvelles
  destinations étaient ignorées sans erreur (test `WebSocketConfigTest`).
- **Authentification STOMP** (`StompAuthChannelInterceptor`, active avec `app.security.enabled=true`) :
  - `CONNECT` exige `Authorization: Bearer <jeton>` (JWT personnel **ou** jeton de session client) ;
  - `/topic/staff/{id}` : seulement si `id` = compte authentifié ;
  - `/topic/client/session/{id}` : seulement si `id` = session du jeton ;
  - `/topic/kds/**` : réservé aux rôles `COOK` et `SERVER` ;
  - toute autre destination est refusée.
- Validé en conditions réelles (sécurité activée) : 5/5 vérifications, voir `scripts/smoke-stomp-auth.mjs`.
- Tests : `StompAuthChannelInterceptorTest` (10) + `WebSocketConfigTest` (3).

### DDP-32 · Backend — Notification persistée + diffusée au personnel
**Statut** : ✅ Done · **Estimation** : 4 h · **Réalisé** : 3 h
- `NotificationServiceImpl.notifyUser` / `notifyRoles` : sauvegarde puis `convertAndSend`.
- Une notification par destinataire pour `notifyRoles` (compteur de non-lues correct par employé).
- Échec WebSocket journalisé en `WARN`, jamais propagé.
- Tests : `NotificationServiceImplTest` (7 tests).

### DDP-33 · Backend — Notification client par session
**Statut** : ✅ Done · **Estimation** : 3 h · **Réalisé** : 2 h
- `notifySession` persiste `recipientSessionId` et diffuse sur `/topic/client/session/{sessionId}`.
- `markAsRead` accepte le destinataire employé **ou** la session cliente, refuse le reste (404).
- Tests : `NotificationServiceImplTest`.

### DDP-34 · Backend — Push KDS sur changement de statut
**Statut** : ✅ Done (Sprint 1/2) · **Estimation** : 2 h
- `KdsWebSocketService` diffuse les transitions vers `/topic/kds`.
- Tests : `KdsWebSocketServiceTest` (4 tests) + `OrderServiceImplTest.envoiEnCuisineDiffuseAuKds`.

### DDP-35 · Frontend — Client STOMP partagé + reconnexion
**Statut** : ⛔ Bloqué (dépôt frontend absent) · **Estimation** : 4 h
- Client `@stomp/stompjs` + SockJS, reconnexion exponentielle, resynchronisation à la reconnexion.
- **Critères d'acceptation** : coupure réseau simulée → reconnexion automatique < 10 s, aucun doublon d'abonnement.

### DDP-36 · Frontend — Écran de suivi client temps réel
**Statut** : ⛔ Bloqué · **Estimation** : 5 h
- Statuts affichés : « En attente de confirmation », « En cours de cuisson », « Prête / En cours de service ».
- Abonnement à `/topic/client/session/{sessionId}` + repli sur polling REST si WS indisponible.

### DDP-37 · Frontend — Alertes serveur (son + visuel)
**Statut** : ⛔ Bloqué · **Estimation** : 4 h
- Nouvelle commande / plat prêt : bannière + bip (AudioContext débloqué après interaction).
- Abonnement à `/topic/staff/{userId}`.

### DDP-38 · Frontend — KDS temps réel
**Statut** : ⛔ Bloqué · **Estimation** : 4 h
- Abonnement à `/topic/kds`, insertion/suppression de tickets sans rechargement, horodatage relatif.

---

## Epic DDP-40 — Mode hors-ligne (PWA + IndexedDB)

### DDP-41 · Backend — Idempotence des commandes hors-ligne
**Statut** : ✅ Done · **Estimation** : 5 h · **Réalisé** : 4 h
- `CreateOrderRequest.clientRequestId` (≤ 100 caractères, facultatif).
- Index MongoDB unique partiel `idx_session_clientRequestId` sur `(sessionId, clientRequestId)`,
  limité aux documents où `clientRequestId` est une chaîne.
- `placeOrder` : relecture avant création + rattrapage `DuplicateKeyException` (deux retries simultanés).
- Un `clientRequestId` vide/espaces est ignoré → comportement identique à l'existant.
- Tests : `OrderServiceImplTest` (4 tests d'idempotence, dont la course sur l'index unique).
- **Point d'attention** : l'index est créé par Spring Data au démarrage ; sur une base existante,
  vérifier l'absence de doublons avant déploiement (script fourni dans `scripts/`).

### DDP-42 · Backend — Delta de synchronisation du menu
**Statut** : ✅ Done · **Estimation** : 4 h · **Réalisé** : 3 h
- `GET /api/menu/sync` → tout le menu publié (première synchronisation).
- `GET /api/menu/sync?since={ISO-8601}` → uniquement les catégories, plats et options publiés modifiés depuis.
- Le serveur renvoie `serverTime` (horloge serveur, pas celle du client) à réutiliser comme `since`.
- Les éléments devenus invisibles (dépubliés ou archivés) sont listés dans `removedCategoryIds`,
  `removedDishIds`, `removedOptionIds` : la PWA nettoie son cache sans deviner, et le serveur ne
  divulgue jamais un plat non publié.
- Tests : 3 tests dans `MenuServiceImplTest` ; smoke réel : 5 catégories / 17 plats / 11 options,
  puis delta vide immédiatement après.
- **Limite initiale, désormais levée (DDP-52)** : une suppression physique ne laissait aucun
  tombstone. Depuis DDP-52, toute suppression est logique : `removed*Ids` couvre donc aussi les
  catégories, plats et options supprimés.

### DDP-43 · Frontend — Service Worker + app shell
**Statut** : ⛔ Bloqué · **Estimation** : 4 h
- Cache-first sur les assets, network-first sur l'API, page de repli hors-ligne.
- **Critères d'acceptation** : navigation menu < 200 ms en local, application installable (manifest + HTTPS/localhost).

### DDP-44 · Frontend — Schéma IndexedDB (Dexie)
**Statut** : ⛔ Bloqué · **Estimation** : 4 h
- Tables : `menu`, `tables`, `orders`, `outbox`, `meta` (version de schéma + migrations).
- **Critères d'acceptation** : migration v1 → v2 sans perte de données.

### DDP-45 · Frontend — File d'attente et retry des commandes
**Statut** : ⛔ Bloqué · **Estimation** : 6 h
- Chaque commande hors-ligne reçoit un `clientRequestId` stable (UUID généré à la mise en panier).
- Envoi séquentiel, backoff exponentiel, rejeu au retour du réseau / à l'ouverture de l'app.
- **Critères d'acceptation** : 20 commandes créées hors-ligne puis synchronisées → 20 commandes en base,
  zéro doublon (vérifié via l'index unique backend).

### DDP-46 · Frontend — Cache du menu et des tables
**Statut** : ⛔ Bloqué · **Estimation** : 4 h
- Menu et tables lisibles hors-ligne, badge « données du {date} », rafraîchissement au retour en ligne.

### DDP-47 · Recette — Test de charge « 20 commandes en 2 min »
**Statut** : ✅ Done · **Estimation** : 3 h · **Réalisé** : 2 h
- Script Node sans dépendance : `scripts/load-test-orders.mjs` (option `--count`, `--interval`, `--tables`).
- Chaque commande est créée via l'API client réelle, puis relue par son propre jeton : une perte ou un
  doublon fait échouer le script. Le `clientRequestId` porte le `runId` pour vérifier en base.
- **Résultat mesuré (22/11/2026)** : 20/20 commandes persistées en 4,5 s, p50 48 ms, p95 116 ms,
  max 550 ms ; `db.orders.countDocuments({clientRequestId: /^load-…-/})` = 20.
- Variante littérale du cahier des charges : `node scripts/load-test-orders.mjs --interval=6000`
  (20 commandes étalées sur ~2 min).

### DDP-48 · Documentation — Runbook LAN, PWA et sauvegardes
**Statut** : ✅ Done · **Estimation** : 3 h · **Réalisé** : 2 h
- `docs/Runbook-Deploiement-LAN.md` : matériel et réseau, installation Ubuntu/Docker, `.env`,
  démarrage et vérifications, QR code par table, installation PWA (HTTPS obligatoire), sauvegarde et
  restauration MongoDB, checklist sécurité avant ouverture, tableau de dépannage.
- Les commandes de recette du runbook sont celles réellement exécutées (smokes + test de charge).

### DDP-49 · Backend — Mise en conformité CDC v4 (écarts P0)
**Statut** : ✅ Done · **Estimation** : 6 h · **Réalisé** : 3 h
Audit du CDC v4 et du rapport de constats : 2 non-conformités franches et 2 conformités partielles corrigées.

| Écart CDC | Réf. | Correctif |
|---|---|---|
| Le client ne recevait jamais « en préparation » ni « prête » | §2.1, §3.1, §4.2 | `notifyAfterTransition` appelle désormais `notifySession(...)` pour `PREPARING` et `COMPLETED` (topic `/topic/client/session/{id}`) |
| Alerte serveur différée de 30 s | §3.2 « instantanée » | `app.order.server-delay-seconds` passe à **0 par défaut** (`APP_ORDER_SERVER_DELAY_SECONDS`), notification immédiate sans passer par le planificateur |
| Numéro de table absent du ticket KDS | §3.3 | `OrderResponse.tableNumber` + numéro recopié sur `Order` à la création (aucune requête supplémentaire, résiste au renommage/suppression de la table) |
| Temps moyen de préparation absent | §3.4 | `Order.completedAt` horodaté au passage en `COMPLETED` ; `StatisticsResponse.averagePreparationSeconds` (null si aucune commande terminée) |

- Tests ajoutés : notifications client préparation/service, alerte serveur immédiate sans planificateur,
  `tableNumber` dans la réponse de création, calcul et absence du temps moyen → **151 tests, 0 échec**.
- Recette réelle sur la stack Docker : `tableNumber=1` dans `POST /api/client/orders` et dans le ticket KDS ;
  commande visible côté serveur en **110 ms** ; notifications `ORDER_PREPARING` / `ORDER_COMPLETED`
  présentes en base avec `recipientSessionId` ; `averagePreparationSeconds=301` sur 4 commandes terminées.

---

### DDP-50 · Backend — Virtual Threads et défauts d'environnement sûrs
**Statut** : ✅ Done · **Estimation** : 2 h · **Réalisé** : 1 h
- `spring.threads.virtual.enabled=true` dans `src/main/resources/application.properties` et dans la
  configuration de test : exigence explicite du CDC v4 §4.1.
- **Preuve runtime (image Java 21)** : enregistrement JFR d'une rafale de `GET /api/menu` →
  `9 jdk.VirtualThreadStart`, `eventThread = "tomcat-handler-N" (virtual)`. Un pool classique
  produirait des threads `http-nio-8080-exec-N` : le préfixe `tomcat-handler-` vient du
  `VirtualThreadExecutor` installé par Spring Boot.
- Test `VirtualThreadsTest` : requête HTTP réelle vers une sonde de test, assertion sur
  `java.lang.VirtualThread` (et non sur la classe interne de l'exécuteur Tomcat, trop fragile).
  Limité aux JVM 21+ par `@EnabledForJreRange(min = JRE.JAVA_21)` : ignoré sur un poste JDK 17,
  exécuté en CI et en production.
- Défauts alignés sur le runbook : `.env.example` et `docker-compose.yml` passent à
  `APP_SECURITY_ENABLED=true` / `APP_FIXTURES_ENABLED=false` (avant : `false` / `true`).
  Un `.env` local (gitignoré) peut conserver le mode démo ; il ne doit jamais être copié en production.
- Runbook : amorçage explicite en deux étapes (fixtures ON + sécurité OFF pour créer les comptes,
  puis retour au mode sûr) et rappel que le `.env` de démonstration reste local.
- **Recette du mode sûr** (`APP_SECURITY_ENABLED=true`, `APP_FIXTURES_ENABLED=false`) : `401` sans
  jeton sur `/api/admin/**` et `/api/staff/**` ; `403` pour serveur et cuisinier sur
  `/api/admin/statistics` ; `200` pour l'admin avec paramètres ; menu public `200` ; login OK ;
  `smoke-stomp-auth.mjs` 5/5.

---

### DDP-51 · Backend — Repli REST des notifications
**Statut** : ✅ Done · **Estimation** : 2 h · **Réalisé** : 2 h
Le seul canal de notification était STOMP : une coupure WebSocket (proxy, veille, réseau instable)
rendait les notifications invisibles jusqu'au rechargement. Le service exposait déjà `listForUser`,
`listForSession`, `countUnread` et `markAsRead` ; il manquait l'API.

| Route | Destinataire | Authentification |
|---|---|---|
| `GET /api/client/notifications?since&limit` | client | `Authorization: Bearer <jeton de session>` |
| `PATCH /api/client/notifications/{id}/read` | client | idem |
| `GET /api/staff/notifications?since&limit` | personnel | JWT, ou `X-Staff-Role` + `X-Staff-Id` en développement |
| `GET /api/staff/notifications/unread-count` | personnel | idem |
| `PATCH /api/staff/notifications/{id}/read` | personnel | idem |

- `since` (ISO-8601) ne renvoie que les notifications postérieures : rattrapage après une coupure.
- `limit` est borné à **200** côté service (50 par défaut) : un client ne peut pas demander toute la
  collection.
- Cloisonnement : marquer la notification d'un autre destinataire renvoie **404** (et non 403, pour ne
  pas révéler son existence) ; une session ne voit que ses propres notifications.
- Le canal STOMP reste nominal ; le REST ne fait que lire et acquitter, sans double envoi.
- Tests : 12 tests HTTP (`NotificationControllerTest`) + 2 tests de service (filtre `since`, borne 200).
- Recette réelle : le client lit `ORDER_PREPARING` avec son jeton puis la marque `read=true` ;
  personnel : 5 notifications, pastille `unread=72`, `since` futur → 0, sans rôle → 401, rôle `ADMIN`
  → 403, notification d'autrui → 404.

### DDP-52 · Backend — Tombstones par suppression logique
**Statut** : ✅ Done · **Estimation** : 3 h · **Réalisé** : 3 h
Avant ce ticket, `deleteDish`/`deleteOption` supprimaient physiquement l'élément s'il n'avait jamais
été commandé, et `deleteCategory` supprimait toujours physiquement. La PWA ne recevait alors aucun
tombstone : son cache hors-ligne conservait une catégorie ou un plat fantôme.

- `Category.deleted` ajouté (comme `Dish.deleted` et `DishOption.deleted`).
- `deleteCategory`, `deleteDish` et `deleteOption` passent **toujours** par une suppression logique :
  `deleted=true` + `published=false`, puis sauvegarde. Les options d'un plat supprimé sont archivées
  avec lui.
- `syncPublishedMenu` liste dans `removedCategoryIds`, `removedDishIds` et `removedOptionIds` tout
  élément `!published || deleted`, y compris une catégorie archivée.
- Toutes les lectures filtrent `deleted` : menu client, catégories publiées, plats d'une catégorie,
  liste admin, `requireCategory`/`requireActiveDish`/`requireActiveOption` (404 sur un élément
  archivé) et contrôle de doublon de nom (un nom libéré peut être réutilisé).
- `OrderRepository` retiré de `MenuServiceImpl` : la décision de suppression ne dépend plus de
  l'historique des commandes.
- Tests : `MenuServiceImplTest` (18 tests) couvre catégorie vide archivée, plat jamais commandé
  archivé, option archivée et delta signalant les catégories/options archivées.

### DDP-53 · Backend — Couverture HTTP des contrôleurs
**Statut** : ✅ Done · **Estimation** : 4 h · **Réalisé** : 4 h
Les contrôleurs n'étaient couverts que par les tests de service et les smokes Docker. 12 contrôleurs
reçoivent désormais des tests `MockMvc` standalone (sans Spring ni MongoDB), sur les routes réelles :

| Contrôleur | Points couverts |
|---|---|
| `HealthController` | `200`, `status=UP` |
| `ClientSessionController` | ouverture, jeton renvoyé, table invalide `400`, authentification, jeton absent `400` |
| `ClientOrderController` | `201`, jeton absent `401`, corps vide `400`, quantité `0` `400` |
| `MenuController` | menu, catégories, plats, `categoryId` absent/invalide `400`, sync complet/delta, date invalide `400` |
| `MenuProposalController` | cuisinier `200`, serveur `403`, sans rôle `401`, corps invalide `400`, proposition d'autrui `404`, admin `200`/`403`, décision absente `400` |
| `OrderController` | client `200`/`401`, personnel `200`, filtre de statut, rôle `401`/`403`, détail, présence, modification serveur, refus cuisinier, annulation de ligne, motif absent `400` |
| `ServerCallController` | appel client `200`/`401`, liste serveur, cuisinier `403`, sans rôle `401`, acquittement tracé, identité absente `401` |
| `StaffController` | liste/détail/création/modification admin, `401`/`403`, email invalide `400`, reset `204`, mot de passe court `400` |
| `StaffOrderController` | transitions serveur/cuisinier, `401`/`403`, rôle inconnu `400`, statut absent `400`, motif requis `400`, transition interdite `409` |
| `StaffSessionController` | liste, filtre par table, cuisinier `403`, sans rôle `401`, paiement, réinitialisation |
| `StatisticsController` | période `200`, période absente `400`, date invalide `400`, `401`/`403`, période transmise |
| `TableController` | liste/détail/création/modification/suppression, `401`/`403`, numéro invalide `400`, suppression `204` |

- 85 tests ajoutés ; aucune dépendance à MongoDB ni à un contexte Spring complet.

---

## Récapitulatif de charge

| Statut | Tickets | Heures |
|---|---|---|
| ✅ Done | DDP-31, 32, 33, 34, 41, 42, 47, 48, 49, 50, 51, 52, 53 | 39 h (réalisées) |
| 🟡 En cours | — | — |
| ⬜ À faire | — | — |
| ⛔ Bloqué (frontend, hors périmètre) | DDP-35, 36, 37, 38, 43, 44, 45, 46 | 35 h |
| **Total Sprint 3** | **19 tickets** (dont 2 ajoutés) | **≈ 74 h** |

> Le cahier des charges annonce 35–45 h. Le **périmètre backend est terminé** (39 h réalisées) :
> conformité CDC v4, durcissement de l'environnement, repli REST des notifications, tombstones et
> couverture HTTP des contrôleurs. Les 35 h restantes concernent uniquement le frontend React PWA,
> **explicitement hors périmètre** de ce lot.

## Validation exécutée (22/11/2026)

| Vérification | Résultat |
|---|---|
| Suite complète (`.\mvnw.cmd test`, stack MongoDB démarrée) | **254 tests, 0 échec** (253 exécutés + 1 ignoré : `VirtualThreadsTest`, JVM locale 17) |
| Couverture HTTP des contrôleurs | **85 tests** sur les 12 contrôleurs restants (routes, validation, `401`/`403`, `404`, `409`, `204`) |
| Stack Docker (`docker compose up -d --build`) | mongodb, backend et nginx `healthy` |
| Repli REST des notifications (22/11/2026) | client : `ORDER_PREPARING` lu puis `read=true` ; personnel : 5 notifications, `unread=72`, `since` futur → 0, sans rôle → 401, `ADMIN` → 403, notification d'autrui → 404 |
| Virtual Threads — preuve JFR (image Java 21) | 9 `jdk.VirtualThreadStart`, `eventThread = "tomcat-handler-N" (virtual)` |
| Mode sûr (`APP_SECURITY_ENABLED=true`, `APP_FIXTURES_ENABLED=false`) | `401` sans jeton, `403` serveur/cuisinier sur `/api/admin/**`, `200` admin, menu public `200`, login OK |
| Conformité CDC — `tableNumber` (22/11/2026) | `POST /api/client/orders` → `tableNumber=1` ; ticket `GET /api/staff/kds/orders` → `tableNumber=1` |
| Conformité CDC — alerte serveur immédiate | commande visible dans `GET /api/staff/orders` en **110 ms** (délai 0) |
| Conformité CDC — notifications client | `ORDER_PREPARING` et `ORDER_COMPLETED` en base avec `recipientSessionId` renseigné |
| Conformité CDC — temps moyen de préparation | `averagePreparationSeconds=301` sur 4 commandes terminées |
| Smoke `node scripts/smoke-sprint3.mjs` | 8/8 : santé, sync complet, sync delta, session, idempotence, login, notification staff, notification client |
| Sécurité STOMP, stack avec `APP_SECURITY_ENABLED=true` (`node scripts/smoke-stomp-auth.mjs`) | 5/5 : JWT personnel accepté, notifications d'autrui refusées, session client acceptée, session d'autrui refusée, connexion sans jeton refusée |
| Rejeu du même `clientRequestId` | 1 seul document `orders` en base |
| Index `idx_session_clientRequestId` | présent, `unique: true`, filtre partiel `clientRequestId: string` |
| Test de charge `node scripts/load-test-orders.mjs` | **20/20** commandes persistées, p50 48 ms, p95 116 ms, max 550 ms |
| Vérification en base du run de charge | `commandes_du_test=20` (runId `load-1795379848384`) |
| Runbook `docs/Runbook-Deploiement-LAN.md` | rédigé et aligné sur les commandes réellement exécutées |

> Le smoke test a détecté un défaut réel : le broker simple n'écoutait que `/topic/kds`.
> Corrigé (`/topic`) + test `WebSocketConfigTest`.

## Definition of Done (Sprint 3)

1. Code fusionné sur `develop` via PR relue.
2. Tests unitaires verts (`mvnw test`) et aucun test d'intégration cassé.
3. Smoke test Docker : stack `healthy`, login, commande, transition de statut, notification reçue.
4. Documentation mise à jour (ce fichier + README si contrat d'API modifié).
5. Aucune régression de sécurité : un client ne peut lire que ses propres données.

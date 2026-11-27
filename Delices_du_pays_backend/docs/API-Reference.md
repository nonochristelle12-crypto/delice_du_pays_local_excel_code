# Inventaire des endpoints de l'API

> Généré automatiquement par `scripts/export-api-endpoints.ps1` le 26/11/2026 00:03.
> Total : **52 endpoints**. La version Excel est dans `docs/API-Endpoints.csv`.

| Méthode | Chemin | Accès | Description | Réponses |
|---|---|---|---|---|
| GET | `/api/admin/menu-proposals` | ADMIN (JWT) | File des propositions en attente, la plus ancienne d'abord. | 200 liste \| 401 rôle admin absent \| 403 rôle insuffisant |
| GET | `/api/admin/menu-proposals/{id}` | ADMIN (JWT) | Détail d'une proposition (admin). | 200 proposition \| 401 rôle admin absent \| 403 rôle insuffisant \| 404 proposition inconnue |
| POST | `/api/admin/menu-proposals/{id}/review` | ADMIN (JWT) | Approuve (applique au menu) ou rejette (motif obligatoire) une proposition. | 200 décision appliquée \| 400 décision ou motif manquant \| 401 rôle admin absent \| 403 rôle insuffisant \| 404 proposition inconnue \| 409 proposition déjà traitée |
| GET | `/api/admin/staff` | ADMIN (JWT) | Liste les comptes du personnel (GET /api/admin/staff). | 200 liste \| 401 rôle admin absent \| 403 rôle insuffisant. |
| POST | `/api/admin/staff` | ADMIN (JWT) | Crée un compte du personnel (POST /api/admin/staff). | 200 compte créé \| 400 corps invalide \| 401 rôle admin absent \| 403 rôle insuffisant \| 409 email déjà utilisé. |
| GET | `/api/admin/staff/{id}` | ADMIN (JWT) | Retourne le détail d'un compte (GET /api/admin/staff/{id}). | 200 compte \| 401 rôle admin absent \| 403 rôle insuffisant \| 404 compte inconnu. |
| PUT | `/api/admin/staff/{id}` | ADMIN (JWT) | Modifie un compte (PUT /api/admin/staff/{id}). | 200 compte modifié \| 400 corps invalide \| 401 rôle admin absent \| 403 rôle insuffisant \| 404 compte inconnu \| 409 email déjà utilisé. |
| POST | `/api/admin/staff/{id}/reset-password` | ADMIN (JWT) | Réinitialise le mot de passe d'un compte (POST /api/admin/staff/{id}/reset-password). | 204 réinitialisé \| 400 mot de passe provisoire invalide \| 401 rôle admin absent \| 403 rôle insuffisant \| 404 compte inconnu. |
| GET | `/api/admin/statistics` | ADMIN (JWT) | Statistiques sur la période [from, to[ (ISO-8601, ex. 2026-11-01T00:00:00Z). | 200 statistiques \| 400 période absente, invalide ou supérieure à 1 an \| 401 rôle admin absent \| 403 rôle insuffisant |
| GET | `/api/admin/tables` | ADMIN (JWT) | Liste les tables du restaurant (GET /api/admin/tables). | 200 liste \| 401 rôle admin absent \| 403 rôle insuffisant. |
| POST | `/api/admin/tables` | ADMIN (JWT) | Crée une table (POST /api/admin/tables). | 200 table créée \| 400 numéro ou corps invalide \| 401 rôle admin absent \| 403 rôle insuffisant \| 409 numéro de table déjà utilisé. |
| DELETE | `/api/admin/tables/{id}` | ADMIN (JWT) | Supprime une table (DELETE /api/admin/tables/{id}). | 204 supprimée \| 401 rôle admin absent \| 403 rôle insuffisant \| 404 table inconnue. |
| GET | `/api/admin/tables/{id}` | ADMIN (JWT) | Retourne le détail d'une table (GET /api/admin/tables/{id}). | 200 table \| 401 rôle admin absent \| 403 rôle insuffisant \| 404 table inconnue. |
| PUT | `/api/admin/tables/{id}` | ADMIN (JWT) | Modifie une table (PUT /api/admin/tables/{id}). | 200 table modifiée \| 400 corps invalide \| 401 rôle admin absent \| 403 rôle insuffisant \| 404 table inconnue \| 409 numéro déjà utilisé. |
| GET | `/api/admin/tables/{id}/qr` | ADMIN (JWT) | Renvoie l'image PNG du QR code d'une table (GET /api/admin/tables/{id}/qr). | 200 image PNG \| 400 taille invalide \| 401 rôle admin absent \| 403 rôle insuffisant \| 404 table inconnue. |
| POST | `/api/auth/change-password` | PUBLIC / JWT | Modifie le mot de passe du compte connecté (POST /api/auth/change-password). | 204 modifié \| 400 nouveau mot de passe invalide \| 401 non authentifié ou ancien mot de passe incorrect. |
| POST | `/api/auth/login` | PUBLIC / JWT | Authentifie un membre du personnel (POST /api/auth/login). | 200 jeton JWT + profil \| 400 corps invalide \| 401 identifiants incorrects ou compte désactivé. |
| POST | `/api/auth/logout` | PUBLIC / JWT | Déconnecte le personnel (POST /api/auth/logout). | 204 sans contenu. |
| GET | `/api/auth/me` | PUBLIC / JWT | Retourne le profil du compte connecté (GET /api/auth/me). | 200 profil \| 401 non authentifié. |
| POST | `/api/client/calls` | CLIENT (jeton de session) | Le client appelle le serveur depuis sa table. Un seul appel en attente par session. | 200 appel enregistré \| 401 jeton de session manquant ou invalide \| 409 appel déjà en cours pour cette table |
| GET | `/api/client/notifications` | CLIENT (jeton de session) | Notifications de la session, la plus récente d'abord. | 200 liste \| 400 date mal formée \| 401 jeton manquant ou session invalide/expirée/fermée. |
| PATCH | `/api/client/notifications/{id}/read` | CLIENT (jeton de session) | Marque une notification comme lue. | 200 notification mise à jour \| 401 jeton invalide \| 404 notification inconnue ou d'une autre session. |
| GET | `/api/client/orders` | CLIENT (jeton de session) | Suivi des commandes de la session courante (vue client). | 200 liste \| 401 jeton de session manquant ou invalide |
| POST | `/api/client/orders` | CLIENT (jeton de session) | Passe une commande (POST /api/client/orders). | 201 commande creee (vue client) \| 400 corps invalide \| 401 jeton manquant ou session invalide/expiree/fermee \| 404 plat ou option inconnue/non publiee/archivee \| 409 plat indisponible, table desactivee. |
| GET | `/api/client/orders/{id}` | CLIENT (jeton de session) | Détail d'une commande de la session courante (vue client). | 200 commande \| 401 jeton invalide \| 404 commande inconnue ou appartenant à une autre session |
| POST | `/api/client/orders/{id}/cancel` | CLIENT (jeton de session) | Annulation par le client, possible tant que la commande est en attente. | 200 commande annulée \| 401 jeton invalide \| 404 commande inconnue \| 409 commande non annulable |
| GET | `/api/client/session/authenticate` | CLIENT (jeton de session) | Authentifie un client par son jeton et met à jour sa dernière activité. | 200 session \| 400 jeton manquant \| 401 session invalide ou expirée |
| POST | `/api/client/session/open` | CLIENT (jeton de session) | Ouvre une session sur la table choisie (numéro saisi ou lu dans le QR code). | 200 session ouverte \| 400 numéro de table invalide \| 409 table inactive ou indisponible |
| GET | `/api/health` | PUBLIC | Point de santé minimal exposé par l'API. |  |
| GET | `/api/menu` | PUBLIC | Menu complet pour la PWA : catégories, plats et options publiés, non archivés. | 200 menu publié |
| GET | `/api/menu/categories` | PUBLIC | Catégories publiées, dans l'ordre d'affichage. | 200 catégories publiées |
| GET | `/api/menu/dishes` | PUBLIC | Plats publiés et disponibles d'une catégorie donnée (filtre du menu). | 200 plats publiés \| 400 categoryId manquant ou invalide |
| GET | `/api/menu/sync` | PUBLIC | Synchronisation hors-ligne du menu publié. | 200 menu complet ou delta \| 400 date since invalide |
| GET | `/api/staff/calls` | STAFF (JWT) | Appels en attente, le plus ancien d'abord (écran serveur). | 200 liste \| 401 rôle serveur absent \| 403 rôle insuffisant |
| PATCH | `/api/staff/calls/{id}/acknowledge` | STAFF (JWT) | Un serveur prend l'appel en charge ; le client est notifié. | 200 appel acquitté \| 401 identité du serveur absente \| 403 rôle insuffisant \| 404 appel inconnu \| 409 appel déjà acquitté |
| GET | `/api/staff/kds/orders` | STAFF (JWT) | File d'attente cuisine (GET /api/staff/kds/orders?status=SENT_TO_KITCHEN). | 200 file de commandes \| 400 rôle inconnu \| 401 rôle absent \| 403 rôle insuffisant |
| GET | `/api/staff/kds/orders/{id}` | STAFF (JWT) | Détail d'une commande (GET /api/staff/kds/orders/{id}). | 200 commande \| 401 rôle absent \| 403 rôle insuffisant \| 404 commande inconnue |
| GET | `/api/staff/menu-proposals` | STAFF (JWT) | Propositions du cuisinier connecté, la plus récente d'abord. | 200 liste \| 401 rôle cuisinier absent \| 403 rôle insuffisant |
| POST | `/api/staff/menu-proposals` | STAFF (JWT) | Soumet une proposition (statut PENDING). | 200 proposition créée \| 400 corps invalide \| 401 rôle cuisinier absent \| 403 rôle insuffisant |
| GET | `/api/staff/menu-proposals/{id}` | STAFF (JWT) | Détail d'une proposition du cuisinier connecté (les autres sont invisibles : 404). | 200 proposition \| 401 rôle cuisinier absent \| 403 rôle insuffisant \| 404 proposition inconnue ou appartenant à un autre cuisinier |
| GET | `/api/staff/notifications` | STAFF (JWT) | Notifications du membre du personnel connecté, la plus récente d'abord. | 200 liste \| 400 date mal formée \| 401 rôle ou identité manquants \| 403 rôle ADMIN. |
| PATCH | `/api/staff/notifications/{id}/read` | STAFF (JWT) | Marque une notification comme lue. | 200 notification mise à jour \| 401 rôle ou identité manquants \| 403 rôle ADMIN \| 404 notification inconnue ou adressée à quelqu'un d'autre. |
| GET | `/api/staff/notifications/unread-count` | STAFF (JWT) | Nombre de notifications non lues (pastille). | 200 {"unread":n} \| 401 rôle ou identité manquants \| 403 rôle ADMIN. |
| GET | `/api/staff/orders` | STAFF (JWT) | Liste des commandes visibles pour le rôle, la plus ancienne d'abord. | 200 liste \| 400 statut de filtre inconnu \| 401 rôle absent \| 403 rôle insuffisant |
| GET | `/api/staff/orders/{id}` | STAFF (JWT) | Détail d'une commande (vue personnel). | 200 commande \| 401 rôle absent \| 403 rôle insuffisant \| 404 commande inconnue |
| PUT | `/api/staff/orders/{id}` | STAFF (JWT) | Modification des lignes et du commentaire (serveur), tant que la commande n'est pas en cuisine. | 200 commande modifiée \| 400 corps invalide \| 401 rôle absent \| 403 rôle insuffisant \| 404 commande inconnue \| 409 modification interdite à ce stade |
| PATCH | `/api/staff/orders/{id}/items/{itemId}/cancel` | STAFF (JWT) | Annulation d'une ligne (cuisinier, plat en rupture) avec motif. | 200 ligne annulée \| 400 motif manquant \| 401 rôle absent \| 403 rôle insuffisant \| 404 commande ou ligne inconnue \| 409 ligne déjà annulée |
| GET | `/api/staff/orders/{id}/presence` | STAFF (JWT) | Vérifie qu'au moins un client a une session active sur la table de la commande. | 200 présence vérifiée \| 401 rôle absent \| 403 rôle insuffisant \| 404 commande inconnue |
| PATCH | `/api/staff/orders/{id}/status` | STAFF (JWT) | Change le statut d'une commande (PATCH /api/staff/orders/{id}/status). | 200 commande mise à jour \| 400 statut ou motif manquant \| 401 rôle absent \| 403 rôle insuffisant \| 404 commande inconnue \| 409 transition interdite |
| GET | `/api/staff/sessions` | STAFF (JWT) | Liste les sessions actives (toute la salle ou filtrées par table). | 200 sessions actives \| 401 rôle absent \| 403 rôle insuffisant |
| POST | `/api/staff/sessions/{id}/payment` | STAFF (JWT) | Valide le paiement d'une session (la clôture). Le paiement a lieu hors application. | 200 session payée \| 401 rôle absent \| 403 rôle insuffisant \| 404 session inconnue \| 409 session déjà fermée |
| POST | `/api/staff/sessions/{id}/reset` | STAFF (JWT) | Réinitialise manuellement une session (fermeture). Les commandes déjà passées restent dans l'historique. | 200 session réinitialisée \| 401 rôle absent \| 403 rôle insuffisant \| 404 session inconnue \| 409 session déjà fermée |

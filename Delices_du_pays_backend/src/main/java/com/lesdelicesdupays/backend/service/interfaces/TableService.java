package com.lesdelicesdupays.backend.service.interfaces;

import java.util.List;
import java.util.UUID;

import com.lesdelicesdupays.backend.dto.request.RestaurantTableRequest;
import com.lesdelicesdupays.backend.dto.response.RestaurantTableResponse;

/**
 * Contrat de gestion des tables (admin).
 * Politique de suppression : réelle si la table n'a jamais servi, sinon désactivation seulement.
 */
public interface TableService {

    /**
     * Liste les tables.
     * @param activeOnly true = seulement les tables actives
     */
    List<RestaurantTableResponse> listTables(boolean activeOnly);

    /**
     * Renvoie une table. Erreur : RESOURCE_NOT_FOUND.
     */
    RestaurantTableResponse getTable(UUID tableId);

    /**
     * Renvoie une table à partir de son numéro (DDP-52) : résolution d'un tableId depuis le numéro
     * lu dans l'URL du QR code. Erreur : RESOURCE_NOT_FOUND.
     */
    RestaurantTableResponse getTableByNumber(int number);

    /**
     * Crée une table.
     * Erreur : DUPLICATE_RESOURCE si le numéro existe ; le message précise si la table existante est désactivée (à réactiver).
     */
    RestaurantTableResponse createTable(RestaurantTableRequest request);

    /**
     * Modifie une table (numéro, état actif). Désactiver ou réactiver passe par ici (active = false / true).
     * Mêmes erreurs de doublon que createTable.
     */
    RestaurantTableResponse updateTable(UUID tableId, RestaurantTableRequest request);

    /**
     * Supprime définitivement une table qui n'a jamais eu de commande ni de session.
     * Erreur : BUSINESS_RULE_VIOLATION si elle a servi : le message invite à la désactiver.
     */
    void deleteTable(UUID tableId);

    /**
     * Génère l'adresse du QR code de la table (adresse du frontend lue dans la configuration + "/t/" + numéro),
     * l'enregistre et la renvoie. L'image PNG est produite par {@code QrCodeService}
     * (route {@code GET /api/admin/tables/{id}/qr}).
     */
    RestaurantTableResponse generateQRCode(UUID tableId);
}
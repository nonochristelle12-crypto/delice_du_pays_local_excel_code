package com.lesdelicesdupays.backend.service.interfaces;

import java.util.List;
import java.util.UUID;

import com.lesdelicesdupays.backend.dto.request.CancelItemRequest;
import com.lesdelicesdupays.backend.dto.request.ChangeStatusRequest;
import com.lesdelicesdupays.backend.dto.request.CreateOrderRequest;
import com.lesdelicesdupays.backend.dto.request.ModifyOrderRequest;
import com.lesdelicesdupays.backend.dto.response.OrderResponse;
import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.enums.Role;

/**
 * Contrat de gestion des commandes : toutes les règles de statut et de calcul sont dans l'implémentation.
 * Transitions : PENDING → SENT_TO_KITCHEN | REJECTED | CANCELLED ; REJECTED → PENDING (après modification) ;
 * SENT_TO_KITCHEN → PREPARING | CANCELLED ; PREPARING → COMPLETED | CANCELLED. Toute autre transition : INVALID_ORDER_TRANSITION.
 * Politique : une commande n'est jamais supprimée (historique et statistiques) ; elle s'annule.
 */
public interface OrderService {

    // ---------- Client ----------

    /**
     * Passe une commande. La table vient de la session ; les prix sont lus dans le menu (jamais envoyés par le client) :
     * prix unitaire = prix du plat + suppléments des options, total recalculé par le serveur.
     * La commande est enregistrée en PENDING ; le serveur est notifié (ORDER_PLACED) seulement après le délai
     * (app.order.server-delay-seconds), et seulement si elle est toujours PENDING à ce moment.
     * Erreurs : DISH_UNAVAILABLE, RESOURCE_NOT_FOUND (plat ou option inconnu, non publié ou archivé, option d'un autre plat), TABLE_INACTIVE.
     * @param sessionId session du client (issue du jeton)
     */
    OrderResponse placeOrder(UUID sessionId, CreateOrderRequest request);

    /**
     * Commandes de la session, en vue client (statut d'affichage : PENDING → PREPARING → COMPLETED, jamais REJECTED,
     * SENT_TO_KITCHEN affiché PENDING ; motif de rejet masqué).
     */
    List<OrderResponse> listClientOrders(UUID sessionId);

    /**
     * Une commande de la session, en vue client. Erreur : RESOURCE_NOT_FOUND si elle n'appartient pas à cette session.
     */
    OrderResponse getClientOrder(UUID sessionId, UUID orderId);

    /**
     * Annule sa commande, possible tant qu'elle est PENDING (pendant ou après le délai), refusée dès SENT_TO_KITCHEN.
     * Erreurs : RESOURCE_NOT_FOUND (pas la sienne), INVALID_ORDER_TRANSITION.
     * Notifie le serveur si elle lui était déjà visible.
     */
    OrderResponse cancelByClient(UUID sessionId, UUID orderId);

    // ---------- Serveur et cuisinier ----------

    /**
     * Liste les commandes pour le personnel, la plus ancienne d'abord.
     * Pour le rôle SERVER, les commandes PENDING ne sont visibles qu'après le délai d'arrivée.
     * @param status filtre sur un statut, ou null pour toutes les commandes visibles
     * @param actorRole rôle de l'appelant (SERVER ou COOK ; le cuisinier ne voit pas les commandes PENDING ni REJECTED)
     */
    List<OrderResponse> listOrders(OrderStatus status, Role actorRole);

    /**
     * Détail d'une commande (vue personnel). Erreur : RESOURCE_NOT_FOUND.
     */
    OrderResponse getOrder(UUID orderId, Role actorRole);

    /**
     * Vérifie qu'au moins un client a une session active sur la table de la commande (étape « vérifier la présence »).
     */
    boolean verifyPresence(UUID orderId);

    /**
     * Change le statut (route PATCH). Droits vérifiés ici :
     * SERVER → SENT_TO_KITCHEN ou REJECTED ; COOK → PREPARING, COMPLETED ou CANCELLED.
     * Le motif est obligatoire pour REJECTED et CANCELLED (REASON_REQUIRED). Notifie les destinataires prévus
     * (ORDER_TRANSFERRED, ORDER_PREPARING, ORDER_COMPLETED, ORDER_CANCELLED).
     * Erreurs : INVALID_ORDER_TRANSITION, FORBIDDEN (rôle non autorisé pour cette transition), REASON_REQUIRED.
     */
    OrderResponse changeStatus(UUID orderId, ChangeStatusRequest request, Role actorRole);

    /**
     * Modifie les lignes et le commentaire d'une commande (serveur), possible tant qu'elle n'est pas en cuisine
     * (PENDING ou REJECTED). Remet la commande en PENDING et recalcule le total.
     * Erreur : INVALID_ORDER_TRANSITION si elle est déjà en cuisine ou terminée.
     */
    OrderResponse modifyOrder(UUID orderId, ModifyOrderRequest request);

    /**
     * Annule une ligne (cuisinier, plat en rupture) avec motif, recalcule le total et notifie le client.
     * Si toutes les lignes sont annulées, la commande passe CANCELLED.
     * Erreurs : RESOURCE_NOT_FOUND (commande ou ligne), INVALID_ORDER_TRANSITION (commande non active en cuisine).
     */
    OrderResponse cancelItem(UUID orderId, UUID itemId, CancelItemRequest request);
}
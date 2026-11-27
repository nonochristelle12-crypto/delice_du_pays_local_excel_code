package com.lesdelicesdupays.backend.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.enums.Role;

/**
 * Publie les notifications de changement de statut de commande vers l'écran cuisine (KDS)
 * via STOMP/WebSocket.
 * <p>
 * Destinations :
 * <ul>
 *   <li>{@code /topic/kds/orders/cook} — visible par les cuisiniers (ROLE_COOK)</li>
 *   <li>{@code /topic/kds/orders/server} — visible par les serveurs (ROLE_SERVER)</li>
 * </ul>
 * Le frontend connecte un client SockJS/STOMP sur {@code /kds} et s'abonne à la destination
 * correspondant à son rôle.
 */
@Service
public class KdsWebSocketService {

    private final SimpMessagingTemplate messagingTemplate;

    public KdsWebSocketService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Notifie un changement de statut d'une commande aux rôles concernés.
     *
     * @param orderId   identifiant de la commande
     * @param newStatus nouveau statut (SENT_TO_KITCHEN, PREPARING, COMPLETED, CANCELLED, REJECTED)
     * @param actorRole rôle de l'auteur du changement (SERVER ou COOK)
     */
    public void notifyOrderStatusChanged(UUID orderId, OrderStatus newStatus, Role actorRole) {
        KdsNotification notification = new KdsNotification(orderId, newStatus, actorRole, Instant.now());

        // Diffuse aux cuisiniers : ils voient SENT_TO_KITCHEN, PREPARING, COMPLETED, CANCELLED
        if (shouldNotifyCook(newStatus)) {
            messagingTemplate.convertAndSend("/topic/kds/orders/cook", notification);
        }
        // Diffuse aux serveurs : ils voient tous les statuts
        messagingTemplate.convertAndSend("/topic/kds/orders/server", notification);
    }

    private boolean shouldNotifyCook(OrderStatus status) {
        // Le cuisinier ne voit PAS PENDING ni REJECTED
        return status != OrderStatus.PENDING && status != OrderStatus.REJECTED;
    }

    /** Message diffusé aux clients abonnés au KDS. */
    public record KdsNotification(
            UUID orderId,
            OrderStatus status,
            Role actorRole,
            Instant timestamp
    ) {
    }
}

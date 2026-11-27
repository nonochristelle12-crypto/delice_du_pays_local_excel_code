package com.lesdelicesdupays.backend.dto.response;

/**
 * Nombre de notifications non lues d'un membre du personnel (pastille de l'écran).
 * Exposé par le repli REST : le frontend peut rafraîchir la pastille même si le WebSocket est coupé.
 */
public record UnreadCountResponse(
        long unread // Nombre de notifications non lues
) {
}

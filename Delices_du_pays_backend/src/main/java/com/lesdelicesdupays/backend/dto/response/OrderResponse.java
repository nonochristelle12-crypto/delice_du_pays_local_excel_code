package com.lesdelicesdupays.backend.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.lesdelicesdupays.backend.enums.OrderStatus;

/**
 * DTO de réponse pour une commande.
 * Expose id et updatedAt (synchronisation future) ; n'expose PAS synced (donnée interne serveur).
 */
public record OrderResponse(
        UUID id,                          // Identifiant unique de la commande
        UUID tableId,                     // Référence vers la table
        int tableNumber,                  // Numéro de table lisible (ex : 4) : affiché tel quel sur le ticket KDS
        UUID sessionId,                   // Référence vers la session du client qui a passé la commande (jamais son jeton)
        OrderStatus status,               // Statut de la commande (pour le client : statut d'affichage calculé par le service)
        String notes,                     // Instructions globales / commentaires du client
        List<OrderItemResponse> items,    // Lignes de commande
        String rejectionReason,           // Motif de rejet (réservé au personnel : null dans la vue client)
        String cancellationReason,        // Motif d'annulation si status = CANCELLED
        BigDecimal total,                 // Total de la commande (calculé à partir des items non annulés)
        Instant createdAt,                // Date de création de la commande
        Instant updatedAt                 // Date de dernière modification (pour synchronisation offline)
) {
}
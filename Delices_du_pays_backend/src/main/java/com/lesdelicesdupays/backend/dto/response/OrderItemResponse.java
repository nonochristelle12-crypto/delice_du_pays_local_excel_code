package com.lesdelicesdupays.backend.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * DTO de réponse pour une ligne de commande (OrderItem imbriqué dans Order).
 */
public record OrderItemResponse(
        UUID id,                    // Identifiant unique de la ligne
        UUID dishId,                // Référence vers le plat commandé
        List<UUID> optionIds,       // Anciennes options choisies (commandes historiques)
        List<UUID> accompanimentIds,// Accompagnements partagés choisis (DDP-67)
        int quantity,               // Quantité commandée
        BigDecimal unitPrice,       // Prix unitaire au moment de la commande (photo du prix à l'instant T)
        String notes,               // Remarques/instructions spécifiques (ex : "bien cuit")
        boolean cancelled,          // Ligne annulée si true
        String cancellationReason   // Motif d'annulation si cancelled = true
) {
}
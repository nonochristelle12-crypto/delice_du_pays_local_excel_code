package com.lesdelicesdupays.backend.dto.response;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO de réponse pour une table de restaurant.
 * Expose id et updatedAt (synchronisation future) ; n'expose PAS synced (donnée interne serveur).
 */
public record RestaurantTableResponse(
        UUID id,                    // Identifiant unique de la table
        int number,                 // Numéro de table (unique)
        String qrCodeUrl,           // Adresse contenue dans le QR code de la table
        boolean active,             // Active/inactive
        Instant updatedAt           // Date de dernière modification (pour synchronisation offline)
) {
}
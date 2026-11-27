package com.lesdelicesdupays.backend.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * DTO de réponse pour une option de plat.
 */
public record DishOptionResponse(
        UUID id,                    // Identifiant unique de l'option
        UUID dishId,                // Plat auquel l'option appartient
        String name,                // Nom de l'option (ex : "Sans piment")
        BigDecimal extraPrice,      // Supplément de prix en XAF (0 si gratuite)
        boolean published,          // Visible par les clients si true
        Instant updatedAt           // Date de dernière modification (pour synchronisation offline)
) {
}
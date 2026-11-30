package com.lesdelicesdupays.backend.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * DTO de réponse pour un accompagnement partagé.
 */
public record AccompanimentResponse(
        UUID id,                // Identifiant unique de l'accompagnement
        String name,            // Nom de l'accompagnement (ex : "Bâton de manioc")
        BigDecimal extraPrice,  // Supplément unique en XAF (0 si gratuit)
        boolean available,      // Disponible en service si true
        boolean published,      // Visible par les clients si true
        Instant updatedAt       // Date de dernière modification (pour synchronisation offline)
) {
}

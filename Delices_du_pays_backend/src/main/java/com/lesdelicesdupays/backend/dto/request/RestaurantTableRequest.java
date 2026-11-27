package com.lesdelicesdupays.backend.dto.request;

import jakarta.validation.constraints.Positive;

/**
 * Corps de la requête de création ou de modification d'une table.
 */
public record RestaurantTableRequest(
        @Positive(message = "Le numéro de table doit être un nombre positif.")
        int number,                  // Numéro de table (unique, vérifié par le service)

        Boolean active               // null = active à la création, inchangée à la modification
) {
}
package com.lesdelicesdupays.backend.dto.request;

import jakarta.validation.constraints.Positive;

/**
 * Corps de la requête d'ouverture d'une session client.
 */
public record OpenSessionRequest(
        @Positive(message = "Le numéro de table doit être un nombre positif.")
        int tableNumber              // Numéro de la table choisie (la table doit exister et être active, vérifié par le service)
) {
}
package com.lesdelicesdupays.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête d'annulation d'une ligne de commande.
 */
public record CancelItemRequest(
        @NotBlank(message = "Le motif d'annulation est obligatoire.")
        @Size(max = 300, message = "Le motif est trop long (300 caractères maximum).")
        String reason                // Motif d'annulation, affiché au client
) {
}
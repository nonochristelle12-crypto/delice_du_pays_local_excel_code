package com.lesdelicesdupays.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de validation ou de rejet d'une proposition de menu (admin uniquement).
 */
public record ReviewProposalRequest(
        @NotNull(message = "La décision est obligatoire.")
        Boolean approved,            // true = approuver et publier, false = rejeter

        @Size(max = 300, message = "Le motif est trop long (300 caractères maximum).")
        String reason                // Motif : obligatoire si approved = false (vérifié par le service)
) {
}
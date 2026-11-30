package com.lesdelicesdupays.backend.dto.request;

import jakarta.validation.constraints.NotNull;

/**
 * Corps de la requête de bascule de disponibilité d'un plat (DDP-66).
 * Le champ {@code available} est obligatoire : true pour remettre le plat en service, false pour le mettre en rupture.
 */
public record AvailabilityRequest(
        @NotNull(message = "L'état de disponibilité est obligatoire.")
        Boolean available
) {
}

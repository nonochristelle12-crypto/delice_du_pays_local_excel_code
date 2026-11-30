package com.lesdelicesdupays.backend.dto.request;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Ligne de commande dans une requête (création ou modification de commande).
 */
public record OrderItemRequest(
        @NotNull(message = "Le plat est obligatoire.")
        UUID dishId,                 // Plat commandé (doit exister, être publié et disponible : vérifié par le service)

        @Size(max = 20, message = "Trop d'options pour un plat.")
        List<UUID> optionIds,        // Anciennes options (DishOption) ; conservé pour compatibilité, peut être absent ou vide

        @Size(max = 20, message = "Trop d'accompagnements pour un plat.")
        List<UUID> accompanimentIds, // Accompagnements partagés choisis (DDP-67) ; peut être absent ou vide

        @Min(value = 1, message = "La quantité doit être au moins 1.")
        @Max(value = 50, message = "La quantité ne peut pas dépasser 50.")
        int quantity,                // Quantité commandée

        @Size(max = 200, message = "Les remarques sont trop longues (200 caractères maximum).")
        String notes                 // Remarques sur la ligne (ex : "bien cuit"), facultatif
) {
}
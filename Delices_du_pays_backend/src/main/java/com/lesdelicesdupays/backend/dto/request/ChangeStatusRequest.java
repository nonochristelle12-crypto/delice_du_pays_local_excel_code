package com.lesdelicesdupays.backend.dto.request;

import com.lesdelicesdupays.backend.enums.OrderStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de changement de statut d'une commande.
 */
public record ChangeStatusRequest(
        @NotNull(message = "Le nouveau statut est obligatoire.")
        OrderStatus status,          // Statut demandé (la transition est vérifiée par le service)

        @Size(max = 300, message = "Le motif est trop long (300 caractères maximum).")
        String reason                // Motif : obligatoire pour REJECTED et CANCELLED, ignoré sinon
) {
}
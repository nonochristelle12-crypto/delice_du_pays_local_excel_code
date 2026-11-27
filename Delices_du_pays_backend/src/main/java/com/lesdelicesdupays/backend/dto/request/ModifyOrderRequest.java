package com.lesdelicesdupays.backend.dto.request;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de modification d'une commande par le serveur.
 */
public record ModifyOrderRequest(
        @Size(max = 500, message = "Le commentaire est trop long (500 caractères maximum).")
        String notes,                // Nouveau commentaire global, facultatif

        @NotEmpty(message = "La commande doit contenir au moins un plat.")
        @Size(max = 50, message = "Une commande ne peut pas dépasser 50 lignes.")
        @Valid                       // Valide aussi chaque ligne de la liste
        List<OrderItemRequest> items // Nouvelles lignes de la commande
) {
}
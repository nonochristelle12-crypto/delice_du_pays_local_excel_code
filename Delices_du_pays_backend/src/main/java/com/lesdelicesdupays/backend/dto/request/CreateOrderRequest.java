package com.lesdelicesdupays.backend.dto.request;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de passage de commande par un client.
 */
public record CreateOrderRequest(
        @Size(max = 500, message = "Le commentaire est trop long (500 caractères maximum).")
        String notes,                // Commentaire global de la commande, facultatif

        @NotEmpty(message = "La commande doit contenir au moins un plat.")
        @Size(max = 50, message = "Une commande ne peut pas dépasser 50 lignes.")
        @Valid                       // Valide aussi chaque ligne de la liste
        List<OrderItemRequest> items, // Lignes de la commande

        /**
         * Identifiant d'idempotence généré par la PWA (UUID ou chaîne stable).
         * Permet de rejouer une commande après une coupure réseau sans créer de doublon :
         * le serveur renvoie la commande déjà enregistrée pour ce même identifiant.
         * Facultatif : sans identifiant, le comportement reste inchangé.
         */
        @Size(max = 100, message = "L'identifiant de requête est trop long (100 caractères maximum).")
        String clientRequestId
) {
}

package com.lesdelicesdupays.backend.dto.request;

import java.util.Map;
import java.util.UUID;

import com.lesdelicesdupays.backend.enums.MenuEntityType;
import com.lesdelicesdupays.backend.enums.ProposalAction;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de proposition de modification du menu.
 */
public record MenuProposalRequest(
        @NotNull(message = "L'action est obligatoire.")
        ProposalAction action,       // CREATE, UPDATE ou DELETE

        @NotNull(message = "Le type d'élément est obligatoire.")
        MenuEntityType entityType,   // DISH, OPTION ou CATEGORY

        UUID targetId,               // Élément visé : obligatoire pour UPDATE et DELETE (vérifié par le service), absent pour CREATE

        @Size(max = 20, message = "Le contenu proposé comporte trop de champs.")
        Map<String, Object> payload  // Contenu proposé (ex : nom, prix) ; obligatoire pour CREATE et UPDATE (vérifié par le service)
) {
}
package com.lesdelicesdupays.backend.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de création ou de modification d'une catégorie (admin uniquement).
 */
public record CategoryRequest(
        @NotBlank(message = "Le nom de la catégorie est obligatoire.")
        @Size(max = 60, message = "Le nom de la catégorie est trop long.")
        String name,                 // Nom de la catégorie (ex : "Entrées")

        @Min(value = 0, message = "L'ordre d'affichage ne peut pas être négatif.")
        int displayOrder,            // Position dans le menu

        Boolean published            // null = publiée à la création, inchangée à la modification ; false = masquée aux clients
) {
}
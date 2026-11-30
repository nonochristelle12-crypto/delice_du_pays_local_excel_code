package com.lesdelicesdupays.backend.dto.request;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de création ou de modification d'un plat (admin uniquement).
 */
public record DishRequest(
        @NotBlank(message = "Le nom du plat est obligatoire.")
        @Size(max = 100, message = "Le nom du plat est trop long.")
        String name,                 // Nom du plat (ex : "Poulet DG")

        @Size(max = 500, message = "La description est trop longue (500 caractères maximum).")
        String description,          // Description affichée au client, facultative

        @NotNull(message = "Le prix est obligatoire.")
        @DecimalMin(value = "0.0", inclusive = false, message = "Le prix doit être supérieur à 0.")
        @Digits(integer = 9, fraction = 2, message = "Le prix est invalide.")
        BigDecimal price,            // Prix en XAF

        @Size(max = 500, message = "L'adresse de l'image est trop longue.")
        @Pattern(regexp = "^(https?://|/).*", message = "L'adresse de l'image doit commencer par http://, https:// ou /.")
        String imageUrl,             // Adresse de la photo, facultative

        @Size(max = 20, message = "Trop d'allergènes.")
        List<@Size(max = 50, message = "Un allergène est trop long.") String> allergens, // Allergènes ; absent ou vide = aucun

        @NotNull(message = "La catégorie est obligatoire.")
        UUID categoryId,             // Catégorie du plat (doit exister, vérifié par le service)

        @Size(max = 50, message = "Trop d'accompagnements pour un plat.")
        List<UUID> accompanimentIds, // Accompagnements partagés associés (DDP-67) ; null = inchangé

        Boolean available,           // null = disponible à la création, inchangé à la modification
        Boolean published            // null = publié à la création, inchangé à la modification
) {
}
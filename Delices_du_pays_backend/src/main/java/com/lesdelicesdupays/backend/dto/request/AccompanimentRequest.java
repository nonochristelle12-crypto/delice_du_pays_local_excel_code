package com.lesdelicesdupays.backend.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de création ou de modification d'un accompagnement (cuisinier ou gérant, sans validation).
 */
public record AccompanimentRequest(
        @NotBlank(message = "Le nom de l'accompagnement est obligatoire.")
        @Size(max = 60, message = "Le nom de l'accompagnement est trop long.")
        String name,                 // Nom de l'accompagnement (ex : "Bâton de manioc")

        @DecimalMin(value = "0.0", message = "Le supplément ne peut pas être négatif.")
        @Digits(integer = 9, fraction = 2, message = "Le supplément est invalide.")
        BigDecimal extraPrice,       // Supplément unique en XAF ; null = 0 (gratuit)

        Boolean available,           // null = disponible à la création, inchangé à la modification
        Boolean published            // null = publié à la création, inchangé à la modification
) {
}

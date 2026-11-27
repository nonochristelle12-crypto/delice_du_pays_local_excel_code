package com.lesdelicesdupays.backend.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de création ou de modification d'une option de plat (admin uniquement).
 */
public record DishOptionRequest(
        @NotNull(message = "Le plat est obligatoire.")
        UUID dishId,                 // Plat auquel l'option appartient (doit exister, vérifié par le service)

        @NotBlank(message = "Le nom de l'option est obligatoire.")
        @Size(max = 60, message = "Le nom de l'option est trop long.")
        String name,                 // Nom de l'option (ex : "Sans piment")

        @DecimalMin(value = "0.0", message = "Le supplément ne peut pas être négatif.")
        @Digits(integer = 9, fraction = 2, message = "Le supplément est invalide.")
        BigDecimal extraPrice,       // Supplément en XAF ; null = 0 (option gratuite)

        Boolean published            // null = publiée à la création, inchangée à la modification
) {
}
package com.lesdelicesdupays.backend.dto.request;

import com.lesdelicesdupays.backend.enums.Role;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de modification d'un compte du personnel (admin uniquement).
 */
public record UpdateStaffRequest(
        @NotBlank(message = "Le nom complet est obligatoire.")
        @Size(max = 100, message = "Le nom complet est trop long.")
        String fullName,             // Nouveau nom complet

        @NotNull(message = "Le rôle est obligatoire.")
        Role role,                   // Nouveau rôle

        @NotNull(message = "L'état actif/inactif est obligatoire.")
        Boolean active               // false = compte désactivé (connexion refusée)
) {
}
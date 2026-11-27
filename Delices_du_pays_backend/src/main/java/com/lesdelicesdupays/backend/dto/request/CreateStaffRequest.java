package com.lesdelicesdupays.backend.dto.request;

import com.lesdelicesdupays.backend.enums.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de création d'un compte du personnel (admin uniquement).
 */
public record CreateStaffRequest(
        @NotBlank(message = "Le nom complet est obligatoire.")
        @Size(max = 100, message = "Le nom complet est trop long.")
        String fullName,             // Nom complet affiché dans l'application

        @NotBlank(message = "L'email est obligatoire.")
        @Email(message = "L'email n'est pas valide.")
        @Size(max = 254, message = "L'email est trop long.")
        String email,                // Email de connexion (unique)

        @NotNull(message = "Le rôle est obligatoire.")
        Role role,                   // SERVER, COOK ou ADMIN

        @NotBlank(message = "Le mot de passe provisoire est obligatoire.")
        @Size(min = 8, max = 72, message = "Le mot de passe provisoire doit contenir entre 8 et 72 caractères.")
        String temporaryPassword     // Mot de passe provisoire à changer à la première connexion
) {
    @Override
    public String toString() { // Le mot de passe ne doit jamais apparaître dans un log
        return "CreateStaffRequest[fullName=" + fullName + ", email=" + email + ", role=" + role + ", temporaryPassword=***]"; // Valeur masquée
    }
}
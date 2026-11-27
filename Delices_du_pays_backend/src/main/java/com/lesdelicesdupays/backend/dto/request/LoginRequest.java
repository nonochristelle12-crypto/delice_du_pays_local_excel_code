package com.lesdelicesdupays.backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de connexion du personnel.
 */
public record LoginRequest(
        @NotBlank(message = "L'email est obligatoire.")
        @Email(message = "L'email n'est pas valide.")
        @Size(max = 254, message = "L'email est trop long.")
        String email,                // Email du compte (le service le met en minuscules)

        @NotBlank(message = "Le mot de passe est obligatoire.")
        @Size(max = 72, message = "Le mot de passe est trop long.")
        String password              // Mot de passe en clair, jamais enregistré ni journalisé
) {
    @Override
    public String toString() { // Le mot de passe ne doit jamais apparaître dans un log
        return "LoginRequest[email=" + email + ", password=***]"; // Valeur masquée
    }
}
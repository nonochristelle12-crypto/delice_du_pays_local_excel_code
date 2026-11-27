package com.lesdelicesdupays.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de réinitialisation du mot de passe d'un compte (admin uniquement).
 */
public record ResetPasswordRequest(
        @NotBlank(message = "Le mot de passe provisoire est obligatoire.")
        @Size(min = 8, max = 72, message = "Le mot de passe provisoire doit contenir entre 8 et 72 caractères.")
        String temporaryPassword     // Mot de passe provisoire, à changer à la prochaine connexion
) {
    @Override
    public String toString() { // Le mot de passe ne doit jamais apparaître dans un log
        return "ResetPasswordRequest[temporaryPassword=***]"; // Valeur masquée
    }
}
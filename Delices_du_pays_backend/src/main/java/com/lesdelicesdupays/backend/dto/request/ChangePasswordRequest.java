package com.lesdelicesdupays.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de la requête de changement de mot de passe.
 */
public record ChangePasswordRequest(
        @NotBlank(message = "L'ancien mot de passe est obligatoire.")
        @Size(max = 72, message = "L'ancien mot de passe est trop long.")
        String oldPassword,          // Mot de passe actuel (vérifié par le service)

        @NotBlank(message = "Le nouveau mot de passe est obligatoire.")
        @Size(min = 8, max = 72, message = "Le nouveau mot de passe doit contenir entre 8 et 72 caractères.")
        String newPassword           // Nouveau mot de passe en clair, haché par le service
) {
    @Override
    public String toString() { // Les mots de passe ne doivent jamais apparaître dans un log
        return "ChangePasswordRequest[oldPassword=***, newPassword=***]"; // Valeurs masquées
    }
}
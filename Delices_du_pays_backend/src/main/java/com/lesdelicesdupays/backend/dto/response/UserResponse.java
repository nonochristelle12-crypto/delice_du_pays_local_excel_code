package com.lesdelicesdupays.backend.dto.response;

import java.time.Instant;
import java.util.UUID;

import com.lesdelicesdupays.backend.enums.Role;

/**
 * DTO de réponse pour un compte du personnel. N'expose JAMAIS le hash du mot de passe.
 */
public record UserResponse(
        UUID id,                    // Identifiant unique du compte
        String email,               // Email de connexion
        String fullName,            // Nom complet
        Role role,                  // SERVER, COOK ou ADMIN
        boolean active,             // false = compte désactivé
        boolean mustChangePassword, // true = changement de mot de passe obligatoire à la prochaine connexion
        Instant createdAt,          // Date de création du compte
        Instant lastLoginAt         // Date de la dernière connexion (null si jamais connecté)
) {
}
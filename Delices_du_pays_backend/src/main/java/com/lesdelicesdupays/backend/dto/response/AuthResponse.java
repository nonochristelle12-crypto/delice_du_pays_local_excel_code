package com.lesdelicesdupays.backend.dto.response;

import java.time.Instant;

/**
 * DTO de réponse à une connexion réussie.
 */
public record AuthResponse(
        String accessToken,         // Jeton JWT à envoyer dans l'en-tête Authorization
        Instant expiresAt,          // Date d'expiration du jeton
        UserResponse user           // Compte connecté (le frontend y lit le rôle et mustChangePassword)
) {
}
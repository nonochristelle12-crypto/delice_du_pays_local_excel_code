package com.lesdelicesdupays.backend.dto.response;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO de réponse à l'ouverture d'une session : seul endroit où le jeton est renvoyé au client.
 */
public record OpenSessionResponse(
        UUID id,                    // Identifiant de la session
        String token,               // Jeton secret que le navigateur renverra à chaque requête
        UUID tableId,               // Table choisie
        Instant openedAt            // Date d'ouverture
) {
}
package com.lesdelicesdupays.backend.dto.response;

import java.time.Instant;
import java.util.UUID;

import com.lesdelicesdupays.backend.enums.SessionStatus;

/**
 * DTO de réponse pour une session client, destiné au personnel. N'expose PAS le jeton de la session.
 */
public record ClientSessionResponse(
        UUID id,                    // Identifiant unique de la session
        UUID tableId,               // Table à laquelle la session est rattachée
        SessionStatus status,       // ACTIVE ou CLOSED
        Instant openedAt,           // Date d'ouverture
        Instant lastActivityAt      // Dernière activité du client
) {
}
package com.lesdelicesdupays.backend.dto.response;

import java.time.Instant;
import java.util.UUID;

import com.lesdelicesdupays.backend.enums.CallStatus;

/**
 * DTO de réponse pour un appel du serveur (bip).
 */
public record ServerCallResponse(
        UUID id,                    // Identifiant unique de l'appel
        UUID tableId,               // Table qui appelle
        Integer tableNumber,        // Numéro lisible de la table (null si table inconnue)
        CallStatus status,          // PENDING ou ACKNOWLEDGED
        Instant calledAt,           // Heure de l'appel
        Instant acknowledgedAt,     // Heure de l'acquittement (null tant qu'en attente)
        UUID acknowledgedBy         // Serveur qui a acquitté (null tant qu'en attente)
) {
}
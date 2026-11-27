package com.lesdelicesdupays.backend.dto.response;

import java.time.Instant;
import java.util.UUID;

import com.lesdelicesdupays.backend.enums.NotificationType;

/**
 * DTO de réponse pour une notification. Les identifiants du destinataire ne sont pas exposés.
 */
public record NotificationResponse(
        UUID id,                    // Identifiant unique de la notification
        NotificationType type,      // Type (commande passée, appel reçu...)
        String message,             // Texte affiché
        boolean read,               // true si déjà lue
        Instant createdAt           // Date de création
) {
}
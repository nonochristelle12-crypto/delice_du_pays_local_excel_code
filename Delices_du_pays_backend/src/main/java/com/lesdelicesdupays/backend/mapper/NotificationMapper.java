package com.lesdelicesdupays.backend.mapper;

import java.util.Collections;
import java.util.List;

import com.lesdelicesdupays.backend.dto.response.NotificationResponse;
import com.lesdelicesdupays.backend.model.Notification;

/**
 * Mapper statique pour convertir Notification (entité MongoDB) en NotificationResponse (DTO API).
 * Les identifiants du destinataire ne sont pas copiés.
 */
public final class NotificationMapper {

    private NotificationMapper() {
        // Classe utilitaire : pas d'instanciation
    }

    /**
     * Convertit une Notification en NotificationResponse.
     * @param notification Entité source (peut être null)
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static NotificationResponse toResponse(Notification notification) {
        if (notification == null) {
            return null;
        }
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getMessage(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }

    /**
     * Convertit une liste de Notification en liste de NotificationResponse.
     * @param notifications Liste d'entités source
     * @return Liste de DTO de réponse (même ordre)
     */
    public static List<NotificationResponse> toResponseList(List<Notification> notifications) {
        if (notifications == null) {
            return Collections.emptyList();
        }
        return notifications.stream()
                .map(NotificationMapper::toResponse)
                .toList();
    }
}
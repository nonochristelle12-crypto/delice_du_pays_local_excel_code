package com.lesdelicesdupays.backend.service.interfaces;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import com.lesdelicesdupays.backend.dto.response.NotificationResponse;
import com.lesdelicesdupays.backend.enums.NotificationType;
import com.lesdelicesdupays.backend.enums.Role;

/**
 * Contrat des notifications : enregistre chaque notification et l'envoie en temps réel (WebSocket) au destinataire.
 * Les méthodes notify... sont appelées par les autres services, les autres par les controllers.
 */
public interface NotificationService {

    /** Notifie un membre du personnel. */
    void notifyUser(UUID userId, NotificationType type, String message);

    /** Notifie tous les comptes actifs ayant l'un des rôles donnés (une notification par destinataire). */
    void notifyRoles(Collection<Role> roles, NotificationType type, String message);

    /** Notifie un client, identifié par sa session. */
    void notifySession(UUID sessionId, NotificationType type, String message);

    /** Taille de page par défaut des listes de notifications. */
    int DEFAULT_LIMIT = 50;

    /**
     * Notifications d'un employé, la plus récente d'abord.
     * @param userId destinataire
     * @param since  ne renvoyer que les notifications créées strictement après cette date (null = pas de filtre)
     * @param limit  nombre maximum de notifications (borné par le service)
     */
    List<NotificationResponse> listForUser(UUID userId, Instant since, int limit);

    /**
     * Notifications d'un client, la plus récente d'abord.
     * @param sessionId session du client
     * @param since     ne renvoyer que les notifications créées strictement après cette date (null = pas de filtre)
     * @param limit     nombre maximum de notifications (borné par le service)
     */
    List<NotificationResponse> listForSession(UUID sessionId, Instant since, int limit);

    /** Les {@value #DEFAULT_LIMIT} dernières notifications d'un employé. */
    default List<NotificationResponse> listForUser(UUID userId) {
        return listForUser(userId, null, DEFAULT_LIMIT);
    }

    /** Les {@value #DEFAULT_LIMIT} dernières notifications d'un client. */
    default List<NotificationResponse> listForSession(UUID sessionId) {
        return listForSession(sessionId, null, DEFAULT_LIMIT);
    }

    /** Nombre de notifications non lues d'un employé (pastille). */
    long countUnread(UUID userId);

    /**
     * Marque une notification comme lue.
     * Erreur : RESOURCE_NOT_FOUND si elle n'est pas adressée à ce destinataire (aucune lecture des notifications des autres).
     * @param recipientId id de l'employé ou de la session du client
     */
    NotificationResponse markAsRead(UUID notificationId, UUID recipientId);

    /**
     * Purge les notifications lues avant la date limite (rétention, tâche planifiée).
     * @return nombre de notifications supprimées
     */
    int purgeReadBefore(Instant limit);
}
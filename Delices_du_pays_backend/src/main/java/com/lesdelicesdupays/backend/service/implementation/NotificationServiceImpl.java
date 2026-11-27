package com.lesdelicesdupays.backend.service.implementation;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.lesdelicesdupays.backend.dto.response.NotificationResponse;
import com.lesdelicesdupays.backend.enums.NotificationType;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ResourceNotFoundException;
import com.lesdelicesdupays.backend.mapper.NotificationMapper;
import com.lesdelicesdupays.backend.model.Notification;
import com.lesdelicesdupays.backend.model.User;
import com.lesdelicesdupays.backend.repository.NotificationRepository;
import com.lesdelicesdupays.backend.repository.UserRepository;
import com.lesdelicesdupays.backend.service.interfaces.NotificationService;

/**
 * Enregistre et distribue les notifications du personnel et des clients.
 * <p>
 * Chaque notification est persistée puis diffusée immédiatement en STOMP :
 * <ul>
 *   <li>personnel : {@code /topic/staff/{userId}} — le frontend s'abonne à sa propre destination ;</li>
 *   <li>client : {@code /topic/client/session/{sessionId}} — le frontend client s'abonne à sa session.</li>
 * </ul>
 * Une panne de diffusion ne doit jamais faire échouer l'action métier : l'erreur est journalisée.
 */
@Service // bean Spring : les autres services pourront l'injecter par son interface
public class NotificationServiceImpl implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);
    private static final String STAFF_TOPIC = "/topic/staff/";
    private static final String CLIENT_SESSION_TOPIC = "/topic/client/session/";

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   UserRepository userRepository,
                                   SimpMessagingTemplate messagingTemplate) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    public void notifyUser(UUID userId, NotificationType type, String message) {
        Notification notification = new Notification(type, message);
        notification.setRecipientUserId(userId);
        sendToStaff(notificationRepository.save(notification));
    }

    @Override
    public void notifyRoles(Collection<Role> roles, NotificationType type, String message) {
        List<User> recipients = userRepository.findByRoleInAndActiveTrue(roles); // comptes actifs seulement
        List<Notification> notifications = recipients.stream()
                .map(user -> {
                    Notification notification = new Notification(type, message);
                    notification.setRecipientUserId(user.getId()); // une notification par destinataire
                    return notification;
                })
                .toList();
        notificationRepository.saveAll(notifications).forEach(this::sendToStaff);
    }

    @Override
    public void notifySession(UUID sessionId, NotificationType type, String message) {
        Notification notification = new Notification(type, message);
        notification.setRecipientSessionId(sessionId);
        Notification saved = notificationRepository.save(notification);
        send(CLIENT_SESSION_TOPIC + sessionId, saved);
    }

    @Override
    public List<NotificationResponse> listForUser(UUID userId, Instant since, int limit) {
        Pageable page = PageRequest.of(0, clamp(limit));
        List<Notification> notifications = (since == null)
                ? notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId, page)
                : notificationRepository.findByRecipientUserIdAndCreatedAtAfterOrderByCreatedAtDesc(userId, since, page);
        return NotificationMapper.toResponseList(notifications);
    }

    @Override
    public List<NotificationResponse> listForSession(UUID sessionId, Instant since, int limit) {
        Pageable page = PageRequest.of(0, clamp(limit));
        List<Notification> notifications = (since == null)
                ? notificationRepository.findByRecipientSessionIdOrderByCreatedAtDesc(sessionId, page)
                : notificationRepository.findByRecipientSessionIdAndCreatedAtAfterOrderByCreatedAtDesc(sessionId, since, page);
        return NotificationMapper.toResponseList(notifications);
    }

    @Override
    public long countUnread(UUID userId) {
        return notificationRepository.countByRecipientUserIdAndReadFalse(userId);
    }

    @Override
    public NotificationResponse markAsRead(UUID notificationId, UUID recipientId) {
        Notification notification = notificationRepository.findById(notificationId)
                .filter(n -> recipientId.equals(n.getRecipientUserId())      // l'employé destinataire...
                        || recipientId.equals(n.getRecipientSessionId()))  // ...ou le client destinataire
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId)); // pas la sienne = introuvable (aucune indication)
        notification.setRead(true);
        return NotificationMapper.toResponse(notificationRepository.save(notification));
    }

    @Override
    public int purgeReadBefore(Instant limit) {
        return (int) notificationRepository.deleteByReadTrueAndCreatedAtBefore(limit);
    }

    // ---------- Diffusion temps réel ----------

    // Borne la taille de page à 1..200 : une valeur venue du client ne doit pas vider la mémoire du serveur
    private static int clamp(int limit) {
        return Math.max(1, Math.min(limit, 200));
    }

    private void sendToStaff(Notification notification) {
        if (notification.getRecipientUserId() != null) {
            send(STAFF_TOPIC + notification.getRecipientUserId(), notification);
        }
    }

    private void send(String destination, Notification notification) {
        try {
            messagingTemplate.convertAndSend(destination, NotificationMapper.toResponse(notification));
        } catch (RuntimeException e) {
            log.warn("Échec de la diffusion WebSocket de la notification " + notification.getId(), e);
        }
    }
}

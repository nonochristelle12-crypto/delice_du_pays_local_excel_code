package com.lesdelicesdupays.backend.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import com.lesdelicesdupays.backend.dto.response.NotificationResponse;
import com.lesdelicesdupays.backend.enums.NotificationType;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ResourceNotFoundException;
import com.lesdelicesdupays.backend.model.Notification;
import com.lesdelicesdupays.backend.model.User;
import com.lesdelicesdupays.backend.repository.NotificationRepository;
import com.lesdelicesdupays.backend.repository.UserRepository;
import com.lesdelicesdupays.backend.service.implementation.NotificationServiceImpl;

/**
 * Tests de la persistance et de la diffusion STOMP des notifications, sans MongoDB ni broker réel.
 */
class NotificationServiceImplTest {

    private NotificationRepository notificationRepository;
    private UserRepository userRepository;
    private SimpMessagingTemplate messagingTemplate;
    private NotificationServiceImpl service;

    @BeforeEach
    void setUp() {
        notificationRepository = mock(NotificationRepository.class);
        userRepository = mock(UserRepository.class);
        messagingTemplate = mock(SimpMessagingTemplate.class);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));
        when(notificationRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new NotificationServiceImpl(notificationRepository, userRepository, messagingTemplate);
    }

    @Test
    @DisplayName("Une notification employé est persistée et diffusée sur la destination personnelle")
    void notificationEmployeDiffusee() {
        UUID userId = UUID.randomUUID();

        service.notifyUser(userId, NotificationType.CALL_RECEIVED, "La table 2 appelle");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals(userId, captor.getValue().getRecipientUserId());
        assertEquals(NotificationType.CALL_RECEIVED, captor.getValue().getType());
        verify(messagingTemplate).convertAndSend(eq("/topic/staff/" + userId), any(NotificationResponse.class));
    }

    @Test
    @DisplayName("Une notification de rôle crée un message par employé actif et le diffuse à chacun")
    void notificationParRoleDiffuseeAUnePersonne() {
        User server1 = user(Role.SERVER);
        User server2 = user(Role.SERVER);
        when(userRepository.findByRoleInAndActiveTrue(List.of(Role.SERVER))).thenReturn(List.of(server1, server2));

        service.notifyRoles(List.of(Role.SERVER), NotificationType.ORDER_PLACED, "Nouvelle commande");

        verify(notificationRepository).saveAll(any());
        verify(messagingTemplate).convertAndSend(eq("/topic/staff/" + server1.getId()), any(NotificationResponse.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/staff/" + server2.getId()), any(NotificationResponse.class));
    }

    @Test
    @DisplayName("Une notification client est diffusée sur la destination de sa session")
    void notificationClientDiffusee() {
        UUID sessionId = UUID.randomUUID();

        service.notifySession(sessionId, NotificationType.ORDER_COMPLETED, "Votre commande est prête");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals(sessionId, captor.getValue().getRecipientSessionId());
        verify(messagingTemplate).convertAndSend(eq("/topic/client/session/" + sessionId),
                any(NotificationResponse.class));
    }

    @Test
    @DisplayName("Une panne du broker ne fait pas échouer l'action métier")
    void panneWebSocketNonBloquante() {
        doThrow(new IllegalStateException("broker indisponible"))
                .when(messagingTemplate).convertAndSend(anyString(), any(Object.class));

        assertDoesNotThrow(() -> service.notifyUser(UUID.randomUUID(),
                NotificationType.MENU_UPDATED, "Le menu a changé"));
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    @DisplayName("Le compteur de notifications non lues est délégué au dépôt")
    void compteurNonLues() {
        UUID userId = UUID.randomUUID();
        when(notificationRepository.countByRecipientUserIdAndReadFalse(userId)).thenReturn(3L);

        assertEquals(3L, service.countUnread(userId));
    }

    @Test
    @DisplayName("Marquer comme lue une notification d'une autre personne renvoie 404")
    void marquageDUneNotificationEtrangereRefuse() {
        Notification notification = new Notification(NotificationType.CALL_RECEIVED, "Appel");
        notification.setRecipientUserId(UUID.randomUUID());
        when(notificationRepository.findById(notification.getId())).thenReturn(Optional.of(notification));

        assertThrows(ResourceNotFoundException.class,
                () -> service.markAsRead(notification.getId(), UUID.randomUUID()));
    }

    @Test
    @DisplayName("Le destinataire peut marquer sa notification comme lue")
    void marquageParLeDestinataire() {
        UUID userId = UUID.randomUUID();
        Notification notification = new Notification(NotificationType.CALL_RECEIVED, "Appel");
        notification.setRecipientUserId(userId);
        when(notificationRepository.findById(notification.getId())).thenReturn(Optional.of(notification));

        NotificationResponse response = service.markAsRead(notification.getId(), userId);

        assertTrue(response.read());
        verify(notificationRepository).save(notification);
    }

    @Test
    @DisplayName("La liste client applique le filtre since et la limite de page")
    void listeClientFiltreeEtLimitee() {
        UUID sessionId = UUID.randomUUID();
        Instant since = Instant.parse("2026-11-22T10:00:00Z");
        Notification notification = new Notification(NotificationType.ORDER_COMPLETED, "Prête");
        notification.setRecipientSessionId(sessionId);
        when(notificationRepository.findByRecipientSessionIdAndCreatedAtAfterOrderByCreatedAtDesc(
                eq(sessionId), eq(since), any(Pageable.class))).thenReturn(List.of(notification));

        List<NotificationResponse> responses = service.listForSession(sessionId, since, 10);

        assertEquals(1, responses.size());
        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);
        verify(notificationRepository).findByRecipientSessionIdAndCreatedAtAfterOrderByCreatedAtDesc(
                eq(sessionId), eq(since), page.capture());
        assertEquals(10, page.getValue().getPageSize());
    }

    @Test
    @DisplayName("La limite demandée par le client est bornée à 200")
    void limiteBornee() {
        UUID userId = UUID.randomUUID();
        when(notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(eq(userId), any(Pageable.class)))
                .thenReturn(List.of());

        service.listForUser(userId, null, 5000);

        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);
        verify(notificationRepository).findByRecipientUserIdOrderByCreatedAtDesc(eq(userId), page.capture());
        assertEquals(200, page.getValue().getPageSize());
    }

    private static User user(Role role) {
        return new User(role.name().toLowerCase() + "@test.cm", "hash", "Test " + role, role);
    }
}

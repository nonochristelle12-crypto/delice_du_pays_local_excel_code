package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.lesdelicesdupays.backend.dto.response.ClientSessionResponse;
import com.lesdelicesdupays.backend.dto.response.NotificationResponse;
import com.lesdelicesdupays.backend.enums.NotificationType;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.model.User;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.service.interfaces.ClientSessionService;
import com.lesdelicesdupays.backend.service.interfaces.NotificationService;

/**
 * Tests HTTP du repli REST des notifications, sans contexte Spring ni MongoDB :
 * authentification, filtrage {@code since}, limitation et cloisonnement des destinataires.
 */
class NotificationControllerTest {

    private static final String JETON = "jeton";

    private ClientSessionService clientSessionService;
    private NotificationService notificationService;
    private MockMvc mockMvc;
    private UUID sessionId;

    @BeforeEach
    void setUp() {
        clientSessionService = mock(ClientSessionService.class);
        notificationService = mock(NotificationService.class);
        sessionId = UUID.randomUUID();
        when(clientSessionService.authenticate(JETON)).thenReturn(new ClientSessionResponse(
                sessionId, UUID.randomUUID(), SessionStatus.ACTIVE, Instant.now(), Instant.now()));
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new ClientNotificationController(clientSessionService, notificationService),
                        new StaffNotificationController(notificationService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Le client sans jeton de session reçoit 401")
    void clientSansJetonRefuse() throws Exception {
        mockMvc.perform(get("/api/client/notifications"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(notificationService);
    }

    @Test
    @DisplayName("Le client lit ses notifications, les plus récentes d'abord")
    void clientListeSesNotifications() throws Exception {
        NotificationResponse notification = notification(false);
        when(notificationService.listForSession(eq(sessionId), isNull(), eq(50)))
                .thenReturn(List.of(notification));

        mockMvc.perform(get("/api/client/notifications").header("Authorization", "Bearer " + JETON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(notification.id().toString()))
                .andExpect(jsonPath("$[0].type").value("ORDER_COMPLETED"))
                .andExpect(jsonPath("$[0].read").value(false));
    }

    @Test
    @DisplayName("Le client rattrape les notifications manquées avec since et limite la page")
    void clientRattrapageDepuisUneDate() throws Exception {
        Instant since = Instant.parse("2026-11-22T10:00:00Z");
        when(notificationService.listForSession(eq(sessionId), eq(since), eq(5))).thenReturn(List.of());

        mockMvc.perform(get("/api/client/notifications")
                        .header("Authorization", "Bearer " + JETON)
                        .param("since", "2026-11-22T10:00:00Z")
                        .param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(notificationService).listForSession(sessionId, since, 5);
    }

    @Test
    @DisplayName("Une date mal formée renvoie 400")
    void clientDateInvalide() throws Exception {
        mockMvc.perform(get("/api/client/notifications")
                        .header("Authorization", "Bearer " + JETON)
                        .param("since", "hier"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Le client marque sa notification comme lue")
    void clientMarqueCommeLue() throws Exception {
        UUID id = UUID.randomUUID();
        when(notificationService.markAsRead(id, sessionId)).thenReturn(
                new NotificationResponse(id, NotificationType.ORDER_COMPLETED, "Prête", true, Instant.now()));

        mockMvc.perform(patch("/api/client/notifications/{id}/read", id)
                        .header("Authorization", "Bearer " + JETON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true));

        verify(notificationService).markAsRead(id, sessionId);
    }

    @Test
    @DisplayName("Le serveur lit ses notifications avec rôle et identité en développement")
    void staffListeAvecRoleEtIdentite() throws Exception {
        UUID userId = UUID.randomUUID();
        when(notificationService.listForUser(eq(userId), isNull(), eq(50)))
                .thenReturn(List.of(notification(false)));

        mockMvc.perform(get("/api/staff/notifications")
                        .header("X-Staff-Role", "SERVER")
                        .header("X-Staff-Id", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("ORDER_COMPLETED"));
    }

    @Test
    @DisplayName("Le personnel sans rôle reçoit 401")
    void staffSansRoleRefuse() throws Exception {
        mockMvc.perform(get("/api/staff/notifications").header("X-Staff-Id", UUID.randomUUID().toString()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(notificationService);
    }

    @Test
    @DisplayName("L'admin n'utilise pas les routes de notifications du personnel (403)")
    void staffRoleAdminRefuse() throws Exception {
        mockMvc.perform(get("/api/staff/notifications")
                        .header("X-Staff-Role", "ADMIN")
                        .header("X-Staff-Id", UUID.randomUUID().toString()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(notificationService);
    }

    @Test
    @DisplayName("Le personnel sans identité reçoit 401")
    void staffSansIdentiteRefuse() throws Exception {
        mockMvc.perform(get("/api/staff/notifications").header("X-Staff-Role", "SERVER"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(notificationService);
    }

    @Test
    @DisplayName("Avec un jeton JWT, l'identité vient du principal (pas de X-Staff-Id)")
    void staffIdentiteDepuisLeJeton() throws Exception {
        StaffPrincipal principal = new StaffPrincipal(
                new User("cuisinier1@test.cm", "hash", "Cuisinier", Role.COOK));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        when(notificationService.listForUser(eq(principal.getId()), isNull(), eq(50))).thenReturn(List.of());

        mockMvc.perform(get("/api/staff/notifications").header("X-Staff-Role", "COOK"))
                .andExpect(status().isOk());

        verify(notificationService).listForUser(principal.getId(), null, 50);
    }

    @Test
    @DisplayName("La pastille des non-lues est exposée en REST")
    void staffCompteurNonLues() throws Exception {
        UUID userId = UUID.randomUUID();
        when(notificationService.countUnread(userId)).thenReturn(3L);

        mockMvc.perform(get("/api/staff/notifications/unread-count")
                        .header("X-Staff-Role", "SERVER")
                        .header("X-Staff-Id", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unread").value(3));
    }

    @Test
    @DisplayName("Le personnel marque sa notification comme lue")
    void staffMarqueCommeLue() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        when(notificationService.markAsRead(id, userId)).thenReturn(
                new NotificationResponse(id, NotificationType.ORDER_PLACED, "Nouvelle commande", true, Instant.now()));

        mockMvc.perform(patch("/api/staff/notifications/{id}/read", id)
                        .header("X-Staff-Role", "SERVER")
                        .header("X-Staff-Id", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true));
    }

    private static NotificationResponse notification(boolean read) {
        return new NotificationResponse(UUID.randomUUID(), NotificationType.ORDER_COMPLETED,
                "Votre commande est prête", read, Instant.now());
    }
}

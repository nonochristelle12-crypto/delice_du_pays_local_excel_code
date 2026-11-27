package com.lesdelicesdupays.backend.controller;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.response.NotificationResponse;
import com.lesdelicesdupays.backend.dto.response.UnreadCountResponse;
import com.lesdelicesdupays.backend.security.StaffIdResolver;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.security.StaffRoleResolver;
import com.lesdelicesdupays.backend.service.interfaces.NotificationService;

/**
 * Repli REST des notifications du personnel (serveur, cuisinier).
 * <p>
 * Le canal nominal reste STOMP ({@code /topic/staff/{userId}}). Ces routes permettent de rattraper
 * les notifications manquées ({@code since}) et de rafraîchir la pastille des non-lues sans WebSocket.
 * <p>
 * Identité : jeton JWT quand la sécurité est active, sinon en-têtes {@code X-Staff-Role} et
 * {@code X-Staff-Id} (développement uniquement, comme les autres routes {@code /api/staff/**}).
 */
@RestController
@RequestMapping("/api/staff/notifications")
public class StaffNotificationController {

    private final NotificationService notificationService;

    public StaffNotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /**
     * Notifications du membre du personnel connecté, la plus récente d'abord.
     * GET /api/staff/notifications?since={ISO-8601}&limit=50
     * Réponses : 200 liste | 400 date mal formée | 401 rôle ou identité manquants | 403 rôle ADMIN.
     */
    @GetMapping
    public List<NotificationResponse> list(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @RequestHeader(value = "X-Staff-Id", required = false) String staffIdHeader,
            @RequestParam(value = "since", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since,
            @RequestParam(value = "limit", defaultValue = "50") int limit) {
        UUID userId = requireStaffUserId(principal, staffRoleHeader, staffIdHeader);
        return notificationService.listForUser(userId, since, limit);
    }

    /**
     * Nombre de notifications non lues (pastille).
     * GET /api/staff/notifications/unread-count
     * Réponses : 200 {"unread":n} | 401 rôle ou identité manquants | 403 rôle ADMIN.
     */
    @GetMapping("/unread-count")
    public UnreadCountResponse unreadCount(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @RequestHeader(value = "X-Staff-Id", required = false) String staffIdHeader) {
        UUID userId = requireStaffUserId(principal, staffRoleHeader, staffIdHeader);
        return new UnreadCountResponse(notificationService.countUnread(userId));
    }

    /**
     * Marque une notification comme lue.
     * PATCH /api/staff/notifications/{id}/read
     * Réponses : 200 notification mise à jour | 401 rôle ou identité manquants | 403 rôle ADMIN
     * | 404 notification inconnue ou adressée à quelqu'un d'autre.
     */
    @PatchMapping("/{id}/read")
    public NotificationResponse markAsRead(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @RequestHeader(value = "X-Staff-Id", required = false) String staffIdHeader,
            @PathVariable("id") UUID id) {
        UUID userId = requireStaffUserId(principal, staffRoleHeader, staffIdHeader);
        return notificationService.markAsRead(id, userId);
    }

    // Vérifie le rôle (401/403) puis résout l'identité du destinataire (JWT, ou X-Staff-Id en développement)
    private UUID requireStaffUserId(StaffPrincipal principal, String staffRoleHeader, String staffIdHeader) {
        StaffRoleResolver.resolve(principal, staffRoleHeader);
        return StaffIdResolver.resolve(principal, staffIdHeader);
    }
}

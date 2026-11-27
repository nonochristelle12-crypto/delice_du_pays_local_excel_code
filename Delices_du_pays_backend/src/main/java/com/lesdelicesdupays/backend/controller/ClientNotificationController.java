package com.lesdelicesdupays.backend.controller;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.response.ClientSessionResponse;
import com.lesdelicesdupays.backend.dto.response.NotificationResponse;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.service.interfaces.ClientSessionService;
import com.lesdelicesdupays.backend.service.interfaces.NotificationService;

/**
 * Repli REST des notifications du client (PWA).
 * <p>
 * Le canal nominal reste STOMP ({@code /topic/client/session/{sessionId}}) : ces routes servent
 * quand le WebSocket est indisponible (proxy, réseau instable, onglet sorti de veille) et permettent
 * de rattraper les notifications manquées avec {@code since}.
 * <p>
 * Le client s'authentifie avec le jeton de session (en-tête {@code Authorization: Bearer <jeton>}).
 * Une notification d'une autre session est introuvable (404), jamais lisible.
 */
@RestController
@RequestMapping("/api/client/notifications")
public class ClientNotificationController {

    private static final String BEARER_PREFIX = "Bearer ";

    private final ClientSessionService clientSessionService;
    private final NotificationService notificationService;

    public ClientNotificationController(ClientSessionService clientSessionService,
                                        NotificationService notificationService) {
        this.clientSessionService = clientSessionService;
        this.notificationService = notificationService;
    }

    /**
     * Notifications de la session, la plus récente d'abord.
     * GET /api/client/notifications?since={ISO-8601}&limit=50
     * Réponses : 200 liste | 400 date mal formée | 401 jeton manquant ou session invalide/expirée/fermée.
     */
    @GetMapping
    public List<NotificationResponse> list(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(value = "since", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since,
            @RequestParam(value = "limit", defaultValue = "50") int limit) {
        ClientSessionResponse session = clientSessionService.authenticate(extractBearerToken(authorization));
        return notificationService.listForSession(session.id(), since, limit);
    }

    /**
     * Marque une notification comme lue.
     * PATCH /api/client/notifications/{id}/read
     * Réponses : 200 notification mise à jour | 401 jeton invalide | 404 notification inconnue ou d'une autre session.
     */
    @PatchMapping("/{id}/read")
    public NotificationResponse markAsRead(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") UUID id) {
        ClientSessionResponse session = clientSessionService.authenticate(extractBearerToken(authorization));
        return notificationService.markAsRead(id, session.id());
    }

    // Extrait le jeton de l'en-tête "Authorization: Bearer <jeton>" ; 401 si absent ou mal formé
    private String extractBearerToken(String authorization) {
        if (authorization != null && authorization.startsWith(BEARER_PREFIX)) {
            String token = authorization.substring(BEARER_PREFIX.length()).trim();
            if (!token.isEmpty()) {
                return token;
            }
        }
        throw new ApiException(ErrorCode.UNAUTHORIZED, "Jeton de session manquant ou mal formé.");
    }
}

package com.lesdelicesdupays.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.response.ClientSessionResponse;
import com.lesdelicesdupays.backend.dto.response.ServerCallResponse;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.security.StaffIdResolver;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.security.StaffRoleResolver;
import com.lesdelicesdupays.backend.service.interfaces.ClientSessionService;
import com.lesdelicesdupays.backend.service.interfaces.ServerCallService;

/**
 * API des appels serveur (bip) : le client appelle le serveur depuis sa table, le serveur acquitte.
 * <p>
 * Client : jeton de session dans l'en-tête {@code Authorization: Bearer <jeton>}.
 * Personnel : rôle dans le jeton JWT, ou en-tête {@code X-Staff-Role: SERVER} en développement.
 */
@Validated
@RestController
public class ServerCallController {

    private static final String BEARER_PREFIX = "Bearer ";

    private final ServerCallService serverCallService;
    private final ClientSessionService clientSessionService;

    public ServerCallController(ServerCallService serverCallService, ClientSessionService clientSessionService) {
        this.serverCallService = serverCallService;
        this.clientSessionService = clientSessionService;
    }

    /**
     * Le client appelle le serveur depuis sa table. Un seul appel en attente par session.
     * Réponses : 200 appel enregistré | 401 jeton de session manquant ou invalide | 409 appel déjà en cours pour cette table
     */
    @PostMapping("/api/client/calls")
    public ServerCallResponse callServer(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        ClientSessionResponse session = clientSessionService.authenticate(extractBearerToken(authorization));
        return serverCallService.callServer(session.id());
    }

    /**
     * Appels en attente, le plus ancien d'abord (écran serveur).
     * Réponses : 200 liste | 401 rôle serveur absent | 403 rôle insuffisant
     */
    @GetMapping("/api/staff/calls")
    public List<ServerCallResponse> listPendingCalls(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader) {
        requireServer(principal, staffRoleHeader);
        return serverCallService.listPendingCalls();
    }

    /**
     * Un serveur prend l'appel en charge ; le client est notifié.
     * Réponses : 200 appel acquitté | 401 identité du serveur absente | 403 rôle insuffisant | 404 appel inconnu | 409 appel déjà acquitté
     */
    @PatchMapping("/api/staff/calls/{id}/acknowledge")
    public ServerCallResponse acknowledge(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @RequestHeader(value = "X-Staff-Id", required = false) String staffIdHeader,
            @PathVariable("id") UUID callId) {
        requireServer(principal, staffRoleHeader);
        UUID serverId = StaffIdResolver.resolve(principal, staffIdHeader);
        return serverCallService.acknowledge(callId, serverId);
    }

    private void requireServer(StaffPrincipal principal, String staffRoleHeader) {
        Role role = StaffRoleResolver.resolve(principal, staffRoleHeader);
        if (role != Role.SERVER) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Accès réservé aux serveurs.");
        }
    }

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

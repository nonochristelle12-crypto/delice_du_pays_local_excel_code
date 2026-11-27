package com.lesdelicesdupays.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.response.ClientSessionResponse;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.security.StaffRoleResolver;
import com.lesdelicesdupays.backend.service.interfaces.ClientSessionService;

/**
 * API du personnel pour les sessions client : écran « clients connectés », encaissement, réinitialisation.
 * <p>
 * Réservé au serveur (ROLE_SERVER). En développement (sécurité désactivée), fournir
 * l'en-tête {@code X-Staff-Role: SERVER}.
 */
@Validated
@RestController
@RequestMapping("/api/staff/sessions")
public class StaffSessionController {

    private final ClientSessionService sessionService;

    public StaffSessionController(ClientSessionService sessionService) {
        this.sessionService = sessionService;
    }

    /**
     * Liste les sessions actives (toute la salle ou filtrées par table).
     * Réponses : 200 sessions actives | 401 rôle absent | 403 rôle insuffisant
     */
    @GetMapping
    public ResponseEntity<List<ClientSessionResponse>> listActiveSessions(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @RequestParam(value = "tableId", required = false) UUID tableId) {
        requireServer(principal, staffRoleHeader);
        return ResponseEntity.ok(sessionService.listActiveSessions(tableId));
    }

    /**
     * Valide le paiement d'une session (la clôture). Le paiement a lieu hors application.
     * Réponses : 200 session payée | 401 rôle absent | 403 rôle insuffisant | 404 session inconnue | 409 session déjà fermée
     */
    @PostMapping("/{id}/payment")
    public ResponseEntity<ClientSessionResponse> validatePayment(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @PathVariable("id") UUID sessionId) {
        requireServer(principal, staffRoleHeader);
        return ResponseEntity.ok(sessionService.validatePayment(sessionId));
    }

    /**
     * Réinitialise manuellement une session (fermeture). Les commandes déjà passées restent dans l'historique.
     * Réponses : 200 session réinitialisée | 401 rôle absent | 403 rôle insuffisant | 404 session inconnue | 409 session déjà fermée
     */
    @PostMapping("/{id}/reset")
    public ResponseEntity<ClientSessionResponse> resetSession(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @PathVariable("id") UUID sessionId) {
        requireServer(principal, staffRoleHeader);
        return ResponseEntity.ok(sessionService.resetSession(sessionId));
    }

    private void requireServer(StaffPrincipal principal, String staffRoleHeader) {
        Role role = StaffRoleResolver.resolve(principal, staffRoleHeader);
        if (role != Role.SERVER) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Accès réservé aux serveurs.");
        }
    }
}

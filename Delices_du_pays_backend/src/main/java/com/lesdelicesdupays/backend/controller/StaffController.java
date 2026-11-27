package com.lesdelicesdupays.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.request.CreateStaffRequest;
import com.lesdelicesdupays.backend.dto.request.ResetPasswordRequest;
import com.lesdelicesdupays.backend.dto.request.UpdateStaffRequest;
import com.lesdelicesdupays.backend.dto.response.UserResponse;
import com.lesdelicesdupays.backend.security.AdminRoleResolver;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.service.interfaces.StaffService;

import jakarta.validation.Valid;

/**
 * API de gestion des comptes du personnel (réservée à l'admin).
 *
 * Endpoints (préfixe admin : cohérent avec SecurityConfig où /api/admin/** exige ROLE_ADMIN) :
 * - GET  /api/admin/staff          → liste tous les comptes
 * - GET  /api/admin/staff/{id}     → détail d'un compte
 * - POST /api/admin/staff          → crée un compte (admin)
 * - PUT  /api/admin/staff/{id}     → modifie un compte (admin)
 * - POST /api/admin/staff/{id}/reset-password → réinitialise le mot de passe (admin)
 *
 * En développement (sécurité désactivée), fournir l'en-tête {@code X-Staff-Role: ADMIN}.
 */
@Validated
@RestController
@RequestMapping("/api/admin/staff")
public class StaffController {

    private final StaffService staffService;

    public StaffController(StaffService staffService) {
        this.staffService = staffService;
    }

    /**
     * Liste les comptes du personnel (GET /api/admin/staff).
     * Réponses : 200 liste | 401 rôle admin absent | 403 rôle insuffisant.
     */
    @GetMapping
    public ResponseEntity<List<UserResponse>> listStaff(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        return ResponseEntity.ok(staffService.listStaff());
    }

    /**
     * Retourne le détail d'un compte (GET /api/admin/staff/{id}).
     * Réponses : 200 compte | 401 rôle admin absent | 403 rôle insuffisant | 404 compte inconnu.
     */
    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getStaff(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @PathVariable("id") UUID id) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        return ResponseEntity.ok(staffService.getStaff(id));
    }

    /**
     * Crée un compte du personnel (POST /api/admin/staff).
     * Réponses : 200 compte créé | 400 corps invalide | 401 rôle admin absent
     * | 403 rôle insuffisant | 409 email déjà utilisé.
     */
    @PostMapping
    public ResponseEntity<UserResponse> createStaff(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @Valid @RequestBody CreateStaffRequest request) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        return ResponseEntity.ok(staffService.createStaff(request));
    }

    /**
     * Modifie un compte (PUT /api/admin/staff/{id}).
     * Réponses : 200 compte modifié | 400 corps invalide | 401 rôle admin absent
     * | 403 rôle insuffisant | 404 compte inconnu | 409 email déjà utilisé.
     */
    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> updateStaff(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateStaffRequest request) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        return ResponseEntity.ok(staffService.updateStaff(id, request, principal == null ? null : principal.getId()));
    }

    /**
     * Réinitialise le mot de passe d'un compte (POST /api/admin/staff/{id}/reset-password).
     * Réponses : 204 réinitialisé | 400 mot de passe provisoire invalide | 401 rôle admin absent
     * | 403 rôle insuffisant | 404 compte inconnu.
     */
    @PostMapping("/{id}/reset-password")
    public ResponseEntity<Void> resetPassword(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @PathVariable("id") UUID id,
            @Valid @RequestBody ResetPasswordRequest request) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        staffService.resetPassword(id, request);
        return ResponseEntity.noContent().build();
    }
}

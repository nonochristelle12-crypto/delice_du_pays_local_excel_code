package com.lesdelicesdupays.backend.controller;

import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.request.ChangeStatusRequest;
import com.lesdelicesdupays.backend.dto.response.OrderResponse;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.service.interfaces.OrderService;

import jakarta.validation.Valid;

/**
 * API REST du personnel (serveur et cuisinier) : transition de statut d'une commande.
 * Le role est lu depuis le jeton JWT du personnel quand la securite est active (app.security.enabled=true).
 * Tant que la securite est desactivee (developpement), le role doit etre fourni explicitement
 * via l'en-tete X-Staff-Role (SERVER ou COOK) ; cet en-tete devra disparaître quand la sécurité sera activée.
 */
@RestController
@RequestMapping("/api/staff/orders")
public class StaffOrderController {

    private final OrderService orderService;

    public StaffOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * Change le statut d'une commande (PATCH /api/staff/orders/{id}/status).
     * Droits verifies par le service : SERVER -> SENT_TO_KITCHEN ou REJECTED ; COOK -> PREPARING, COMPLETED ou CANCELLED.
     * Le motif est obligatoire pour REJECTED et CANCELLED (400 REASON_REQUIRED).
     * Reponses : 200 commande mise a jour (vue personnel) | 400 motif absent / role mal forme
     * | 401 role absent (mode dev) | 403 role non autorise pour cette transition | 404 commande inconnue ou invisible
     * | 409 transition interdite (INVALID_ORDER_TRANSITION).
     * Réponses : 200 commande mise à jour | 400 statut ou motif manquant | 401 rôle absent | 403 rôle insuffisant | 404 commande inconnue | 409 transition interdite
     */
    @PatchMapping("/{id}/status")
    public OrderResponse changeStatus(@PathVariable("id") UUID id,
                                      @AuthenticationPrincipal StaffPrincipal principal,
                                      @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
                                      @Valid @RequestBody ChangeStatusRequest request) {
        Role role = resolveRole(principal, staffRoleHeader);
        return orderService.changeStatus(id, request, role);
    }

    // Role depuis le JWT du personnel si present ; sinon, repli de developpement sur l'en-tete X-Staff-Role
    private Role resolveRole(StaffPrincipal principal, String staffRoleHeader) {
        if (principal != null) { // securite activee : source de verite = jeton verifie
            return principal.getRole();
        }
        if (staffRoleHeader == null || staffRoleHeader.isBlank()) {
            throw new ApiException(ErrorCode.UNAUTHORIZED,
                    "Role du personnel manquant (en-tete X-Staff-Role: SERVER ou COOK en developpement).");
        }
        final Role role;
        try {
            role = Role.valueOf(staffRoleHeader.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ApiException(ErrorCode.INVALID_PARAMETER,
                    "Role inconnu : utilisez SERVER ou COOK.");
        }
        if (role != Role.SERVER && role != Role.COOK) { // l'admin ne pilote pas les commandes via cette route
            throw new ApiException(ErrorCode.FORBIDDEN, "Ce role ne peut pas traiter les commandes.");
        }
        return role;
    }
}

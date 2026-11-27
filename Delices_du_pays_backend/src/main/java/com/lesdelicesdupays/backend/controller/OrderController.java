package com.lesdelicesdupays.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.request.CancelItemRequest;
import com.lesdelicesdupays.backend.dto.request.ModifyOrderRequest;
import com.lesdelicesdupays.backend.dto.response.ClientSessionResponse;
import com.lesdelicesdupays.backend.dto.response.OrderResponse;
import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.security.StaffRoleResolver;
import com.lesdelicesdupays.backend.service.interfaces.ClientSessionService;
import com.lesdelicesdupays.backend.service.interfaces.OrderService;

import jakarta.validation.Valid;

/**
 * API complémentaire des commandes : consultation, modification et annulation de ligne.
 * Les routes de création (POST /api/client/orders), de transition de statut (PATCH /api/staff/orders/{id}/status)
 * et de KDS (GET /api/staff/kds/orders) sont fournies par leurs contrôleurs dédiés (DDP-17, DDP-18, DDP-19).
 * Aucune route ici ne duplique une route existante.
 */
@Validated
@RestController
public class OrderController {

    private static final String BEARER_PREFIX = "Bearer ";

    private final OrderService orderService;
    private final ClientSessionService clientSessionService;

    public OrderController(OrderService orderService, ClientSessionService clientSessionService) {
        this.orderService = orderService;
        this.clientSessionService = clientSessionService;
    }

    // ---------- Client (jeton de session en en-tête Authorization: Bearer <jeton>) ----------

    /**
     * Suivi des commandes de la session courante (vue client).
     * Réponses : 200 liste | 401 jeton de session manquant ou invalide
     */
    @GetMapping("/api/client/orders")
    public List<OrderResponse> listClientOrders(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        ClientSessionResponse session = clientSessionService.authenticate(extractBearerToken(authorization));
        return orderService.listClientOrders(session.id());
    }

    /**
     * Détail d'une commande de la session courante (vue client).
     * Réponses : 200 commande | 401 jeton invalide | 404 commande inconnue ou appartenant à une autre session
     */
    @GetMapping("/api/client/orders/{id}")
    public OrderResponse getClientOrder(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") UUID id) {
        ClientSessionResponse session = clientSessionService.authenticate(extractBearerToken(authorization));
        return orderService.getClientOrder(session.id(), id);
    }

    /**
     * Annulation par le client, possible tant que la commande est en attente.
     * Réponses : 200 commande annulée | 401 jeton invalide | 404 commande inconnue | 409 commande non annulable
     */
    @PostMapping("/api/client/orders/{id}/cancel")
    public OrderResponse cancelByClient(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("id") UUID id) {
        ClientSessionResponse session = clientSessionService.authenticate(extractBearerToken(authorization));
        return orderService.cancelByClient(session.id(), id);
    }

    // ---------- Personnel (serveur et cuisinier) ----------

    /**
     * Liste des commandes visibles pour le rôle, la plus ancienne d'abord.
     * Réponses : 200 liste | 400 statut de filtre inconnu | 401 rôle absent | 403 rôle insuffisant
     */
    @GetMapping("/api/staff/orders")
    public List<OrderResponse> listOrders(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @RequestParam(value = "status", required = false) OrderStatus status) {
        Role role = StaffRoleResolver.resolve(principal, staffRoleHeader);
        return orderService.listOrders(status, role);
    }

    /**
     * Détail d'une commande (vue personnel).
     * Réponses : 200 commande | 401 rôle absent | 403 rôle insuffisant | 404 commande inconnue
     */
    @GetMapping("/api/staff/orders/{id}")
    public OrderResponse getOrder(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @PathVariable("id") UUID id) {
        Role role = StaffRoleResolver.resolve(principal, staffRoleHeader);
        return orderService.getOrder(id, role);
    }

    /**
     * Vérifie qu'au moins un client a une session active sur la table de la commande.
     * Réponses : 200 présence vérifiée | 401 rôle absent | 403 rôle insuffisant | 404 commande inconnue
     */
    @GetMapping("/api/staff/orders/{id}/presence")
    public boolean verifyPresence(@PathVariable("id") UUID id) {
        return orderService.verifyPresence(id);
    }

    /**
     * Modification des lignes et du commentaire (serveur), tant que la commande n'est pas en cuisine.
     * Réponses : 200 commande modifiée | 400 corps invalide | 401 rôle absent | 403 rôle insuffisant | 404 commande inconnue | 409 modification interdite à ce stade
     */
    @PutMapping("/api/staff/orders/{id}")
    public OrderResponse modifyOrder(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @PathVariable("id") UUID id,
            @Valid @RequestBody ModifyOrderRequest request) {
        Role role = StaffRoleResolver.resolve(principal, staffRoleHeader);
        if (role != Role.SERVER) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Seul un serveur peut modifier une commande.");
        }
        return orderService.modifyOrder(id, request);
    }

    /**
     * Annulation d'une ligne (cuisinier, plat en rupture) avec motif.
     * Réponses : 200 ligne annulée | 400 motif manquant | 401 rôle absent | 403 rôle insuffisant | 404 commande ou ligne inconnue | 409 ligne déjà annulée
     */
    @PatchMapping("/api/staff/orders/{id}/items/{itemId}/cancel")
    public OrderResponse cancelItem(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @PathVariable("id") UUID id,
            @PathVariable("itemId") UUID itemId,
            @Valid @RequestBody CancelItemRequest request) {
        Role role = StaffRoleResolver.resolve(principal, staffRoleHeader);
        if (role != Role.COOK) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Seul un cuisinier peut annuler une ligne de commande.");
        }
        return orderService.cancelItem(id, itemId, request);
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

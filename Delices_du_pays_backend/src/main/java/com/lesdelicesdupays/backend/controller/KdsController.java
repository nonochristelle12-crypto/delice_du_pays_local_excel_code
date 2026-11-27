package com.lesdelicesdupays.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.response.OrderResponse;
import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.security.StaffRoleResolver;
import com.lesdelicesdupays.backend.service.interfaces.OrderService;

/**
 * API KDS (Kitchen Display System) : file d'attente cuisine, premier arrivé, premier servi.
 * Le cuisinier ne voit PAS les commandes PENDING (en attente de validation serveur) ni REJECTED.
 * Le serveur peut aussi lire la file (il y voit les mêmes règles que l'écran serveur, délai compris).
 */
@RestController
@RequestMapping("/api/staff/kds")
public class KdsController {

    private final OrderService orderService;

    public KdsController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * File d'attente cuisine (GET /api/staff/kds/orders?status=SENT_TO_KITCHEN).
     * Sans paramètre : toutes les commandes visibles pour le rôle, la plus ancienne d'abord.
     * status (facultatif) : filtre sur un statut (SENT_TO_KITCHEN, PREPARING, COMPLETED, CANCELLED pour le cuisinier).
     * Reponses : 200 liste (peut être vide) | 400 status mal formé | 401/403 rôle absent ou non autorisé
     * Réponses : 200 file de commandes | 400 rôle inconnu | 401 rôle absent | 403 rôle insuffisant
     */
    @GetMapping("/orders")
    public List<OrderResponse> listOrders(@AuthenticationPrincipal StaffPrincipal principal,
                                          @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
                                          @RequestParam(value = "status", required = false) OrderStatus status) {
        Role role = StaffRoleResolver.resolve(principal, staffRoleHeader);
        return orderService.listOrders(status, role);
    }

    /**
     * Détail d'une commande (GET /api/staff/kds/orders/{id}).
     * Erreur : 404 RESOURCE_NOT_FOUND si la commande est inconnue ou invisible pour ce rôle
     * (ex : le cuisinier demande une PENDING — comme si elle n'existait pas).
     * Réponses : 200 commande | 401 rôle absent | 403 rôle insuffisant | 404 commande inconnue
     */
    @GetMapping("/orders/{id}")
    public OrderResponse getOrder(@PathVariable("id") UUID id,
                                  @AuthenticationPrincipal StaffPrincipal principal,
                                  @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader) {
        Role role = StaffRoleResolver.resolve(principal, staffRoleHeader);
        return orderService.getOrder(id, role);
    }
}

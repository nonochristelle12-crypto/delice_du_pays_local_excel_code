package com.lesdelicesdupays.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.request.CreateOrderRequest;
import com.lesdelicesdupays.backend.dto.response.ClientSessionResponse;
import com.lesdelicesdupays.backend.dto.response.OrderResponse;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.service.interfaces.ClientSessionService;
import com.lesdelicesdupays.backend.service.interfaces.OrderService;

import jakarta.validation.Valid;

/**
 * API REST du client (PWA) : passage de commande.
 * Le client s'authentifie avec le jeton de session recu a l'ouverture de session (en-tete Authorization: Bearer <jeton>).
 * Le jeton n'est jamais renvoye ni journalise. La table vient toujours de la session, jamais du navigateur.
 */
@RestController
@RequestMapping("/api/client/orders")
@Validated
public class ClientOrderController {

    private static final String BEARER_PREFIX = "Bearer ";

    private final ClientSessionService clientSessionService;
    private final OrderService orderService;

    public ClientOrderController(ClientSessionService clientSessionService, OrderService orderService) {
        this.clientSessionService = clientSessionService;
        this.orderService = orderService;
    }

    /**
     * Passe une commande (POST /api/client/orders).
     * Les prix sont lus dans le menu cote serveur ; le total est recalcule par le service.
     * Réponses : 201 commande creee (vue client) | 400 corps invalide | 401 jeton manquant ou session invalide/expiree/fermee
     * | 404 plat ou option inconnue/non publiee/archivee | 409 plat indisponible, table desactivee.
     */
    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(@RequestHeader(value = "Authorization", required = false) String authorization,
                                                    @Valid @RequestBody CreateOrderRequest request) {
        ClientSessionResponse session = clientSessionService.authenticate(extractBearerToken(authorization));
        OrderResponse order = orderService.placeOrder(session.id(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }

    // Extrait le jeton de l'en-tete "Authorization: Bearer <jeton>" ; 401 si absent ou mal forme
    private String extractBearerToken(String authorization) {
        if (authorization != null && authorization.startsWith(BEARER_PREFIX)) {
            String token = authorization.substring(BEARER_PREFIX.length()).trim();
            if (!token.isEmpty()) {
                return token;
            }
        }
        throw new ApiException(ErrorCode.UNAUTHORIZED, "Jeton de session manquant ou mal forme.");
    }
}

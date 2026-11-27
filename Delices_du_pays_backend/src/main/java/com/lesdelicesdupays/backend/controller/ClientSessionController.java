package com.lesdelicesdupays.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.request.OpenSessionRequest;
import com.lesdelicesdupays.backend.dto.response.ClientSessionResponse;
import com.lesdelicesdupays.backend.dto.response.OpenSessionResponse;
import com.lesdelicesdupays.backend.service.interfaces.ClientSessionService;

import jakarta.validation.Valid;

/**
 * API client des sessions (une session = un client à une table).
 * <p>
 * Ces routes sont publiques au sens du client : il n'a pas de compte, il s'identifie uniquement
 * par le jeton de session renvoyé à l'ouverture. Les opérations réservées au personnel
 * (liste, paiement, réinitialisation) sont exposées par {@link StaffSessionController}.
 */
@Validated
@RestController
@RequestMapping("/api/client/session")
public class ClientSessionController {

    private final ClientSessionService sessionService;

    public ClientSessionController(ClientSessionService sessionService) {
        this.sessionService = sessionService;
    }

    /**
     * Ouvre une session sur la table choisie (numéro saisi ou lu dans le QR code).
     * Renvoie un jeton à utiliser dans les requêtes suivantes.
     * POST /api/client/session/open
     * Réponses : 200 session ouverte | 400 numéro de table invalide | 409 table inactive ou indisponible
     */
    @PostMapping("/open")
    public ResponseEntity<OpenSessionResponse> openSession(@Valid @RequestBody OpenSessionRequest request) {
        return ResponseEntity.ok(sessionService.openSession(request));
    }

    /**
     * Authentifie un client par son jeton et met à jour sa dernière activité.
     * Le jeton est envoyé en paramètre de requête (jamais dans l'URL côté front : voir Authorization côté commandes).
     * GET /api/client/session/authenticate?token=...
     * Réponses : 200 session | 400 jeton manquant | 401 session invalide ou expirée
     */
    @GetMapping("/authenticate")
    public ResponseEntity<ClientSessionResponse> authenticate(@RequestParam("token") String token) {
        return ResponseEntity.ok(sessionService.authenticate(token));
    }
}

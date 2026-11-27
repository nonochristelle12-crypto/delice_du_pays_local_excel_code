package com.lesdelicesdupays.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.request.ChangePasswordRequest;
import com.lesdelicesdupays.backend.dto.request.LoginRequest;
import com.lesdelicesdupays.backend.dto.response.AuthResponse;
import com.lesdelicesdupays.backend.dto.response.UserResponse;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.service.interfaces.AuthService;

import jakarta.validation.Valid;

/**
 * Point d'entrée de l'authentification du personnel.
 *
 * - POST /api/auth/login    -> retourne le jeton JWT et le profil
 * - POST /api/auth/logout   -> déconnexion (réponse vide, le client supprime le jeton)
 * - POST /api/auth/change-password -> modifie le mot de passe du compte connecté
 * - GET  /api/auth/me       -> retourne le profil du compte connecté
 */
@Validated
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Authentifie un membre du personnel (POST /api/auth/login).
     * Réponses : 200 jeton JWT + profil | 400 corps invalide | 401 identifiants incorrects ou compte désactivé.
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /**
     * Déconnecte le personnel (POST /api/auth/logout).
     * Le JWT est sans état : le serveur ne conserve rien, le client doit supprimer son jeton.
     * Réponses : 204 sans contenu.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        // Le JWT est stateless : la déconnexion côté serveur est une réponse vide.
        // Le client doit supprimer le jeton stocké (localStorage / cookies).
        return ResponseEntity.noContent().build();
    }

    /**
     * Modifie le mot de passe du compte connecté (POST /api/auth/change-password).
     * Réponses : 204 modifié | 400 nouveau mot de passe invalide | 401 non authentifié
     * ou ancien mot de passe incorrect.
     */
    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal StaffPrincipal principal,
                                               @Valid @RequestBody ChangePasswordRequest request) {
        if (principal == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "Non authentifié.");
        }
        authService.changePassword(principal.getId(), request);
        return ResponseEntity.noContent().build();
    }

    /**
     * Retourne le profil du compte connecté (GET /api/auth/me).
     * Réponses : 200 profil | 401 non authentifié.
     */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal StaffPrincipal principal) {
        if (principal == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "Non authentifié.");
        }
        return ResponseEntity.ok(authService.getProfile(principal.getId()));
    }
}

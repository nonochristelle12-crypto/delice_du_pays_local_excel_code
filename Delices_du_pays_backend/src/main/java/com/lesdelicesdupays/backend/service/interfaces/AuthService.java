package com.lesdelicesdupays.backend.service.interfaces;

import java.util.UUID;

import com.lesdelicesdupays.backend.dto.request.ChangePasswordRequest;
import com.lesdelicesdupays.backend.dto.request.LoginRequest;
import com.lesdelicesdupays.backend.dto.response.AuthResponse;
import com.lesdelicesdupays.backend.dto.response.UserResponse;

/**
 * Contrat d'authentification du personnel (le client n'a pas de compte).
 */
public interface AuthService {

    /**
     * Connecte un membre du personnel et met à jour sa date de dernière connexion.
     * Un seul message pour tous les échecs (email inconnu, mauvais mot de passe, compte désactivé) : UNAUTHORIZED « Identifiants incorrects ».
     * @param request email et mot de passe
     * @return jeton d'accès, date d'expiration et profil
     */
    AuthResponse login(LoginRequest request);

    /**
     * Change le mot de passe de l'utilisateur connecté et remet mustChangePassword à false.
     * Erreurs : UNAUTHORIZED si l'ancien mot de passe est faux ; BUSINESS_RULE_VIOLATION si le nouveau est identique à l'ancien.
     * @param userId compte connecté (issu du jeton)
     * @param request ancien et nouveau mot de passe
     */
    void changePassword(UUID userId, ChangePasswordRequest request);

    /**
     * Renvoie le profil du compte connecté.
     * @param userId compte connecté (issu du jeton)
     * @return profil du compte
     */
    UserResponse getProfile(UUID userId);
}
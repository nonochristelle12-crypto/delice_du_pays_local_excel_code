package com.lesdelicesdupays.backend.service.interfaces;

import java.util.List;
import java.util.UUID;

import com.lesdelicesdupays.backend.dto.request.CreateStaffRequest;
import com.lesdelicesdupays.backend.dto.request.ResetPasswordRequest;
import com.lesdelicesdupays.backend.dto.request.UpdateStaffRequest;
import com.lesdelicesdupays.backend.dto.response.UserResponse;

/**
 * Contrat de gestion des comptes du personnel (admin uniquement).
 * Politique : un compte n'est JAMAIS supprimé (il est référencé par les appels, propositions et validations) ; il est désactivé.
 */
public interface StaffService {

    /**
     * Crée un compte avec mot de passe provisoire (mustChangePassword = true).
     * Erreur : DUPLICATE_RESOURCE si l'email existe ; le message précise si le compte existant est désactivé (à réactiver).
     */
    UserResponse createStaff(CreateStaffRequest request);

    /**
     * Modifie nom, rôle et état actif d'un compte. Désactiver un compte coupe son accès immédiatement.
     * Erreur : BUSINESS_RULE_VIOLATION si l'admin se désactive lui-même, change son propre rôle, ou si l'opération laisse le restaurant sans admin actif.
     * @param actorId admin qui effectue la modification
     */
    UserResponse updateStaff(UUID userId, UpdateStaffRequest request, UUID actorId);

    /**
     * Réinitialise le mot de passe d'un compte avec un mot de passe provisoire (mustChangePassword = true).
     */
    void resetPassword(UUID userId, ResetPasswordRequest request);

    /**
     * Liste tous les comptes, actifs et désactivés.
     */
    List<UserResponse> listStaff();

    /**
     * Renvoie un compte. Erreur : RESOURCE_NOT_FOUND.
     */
    UserResponse getStaff(UUID userId);
}
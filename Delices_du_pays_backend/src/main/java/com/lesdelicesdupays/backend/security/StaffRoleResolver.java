package com.lesdelicesdupays.backend.security;

import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;

/**
 * Résolution du rôle du personnel pour les routes /api/staff/**.
 * Source de vérité = jeton JWT du personnel (StaffPrincipal) quand la sécurité est active (app.security.enabled=true).
 * Tant que la sécurité est désactivée (développement) : repli explicite sur l'en-tête X-Staff-Role (SERVER ou COOK) ;
 * cet en-tête devra disparaître quand la sécurité sera activée.
 */
public final class StaffRoleResolver {

    private StaffRoleResolver() {
        // Classe utilitaire, pas d'instanciation
    }

    /**
     * @param principal  le StaffPrincipal du contexte de sécurité (null si la sécurité est désactivée)
     * @param headerRole la valeur brute de l'en-tête X-Staff-Role (null en sécurité activée)
     * @return SERVER ou COOK
     * Erreurs : 401 UNAUTHORIZED si aucun rôle fourni (mode dev) ; 400 INVALID_PARAMETER si mal formé ; 403 FORBIDDEN pour ADMIN.
     */
    public static Role resolve(StaffPrincipal principal, String headerRole) {
        if (principal != null) { // sécurité activée : le jeton vérifié fait foi
            return principal.getRole();
        }
        if (headerRole == null || headerRole.isBlank()) {
            throw new ApiException(ErrorCode.UNAUTHORIZED,
                    "Rôle du personnel manquant (en-tête X-Staff-Role: SERVER ou COOK en développement).");
        }
        final Role role;
        try {
            role = Role.valueOf(headerRole.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ApiException(ErrorCode.INVALID_PARAMETER, "Rôle inconnu : utilisez SERVER ou COOK.");
        }
        if (role != Role.SERVER && role != Role.COOK) { // l'admin ne pilote pas les écrans cuisine via cette route
            throw new ApiException(ErrorCode.FORBIDDEN, "Ce rôle n'a pas accès à cette route.");
        }
        return role;
    }
}

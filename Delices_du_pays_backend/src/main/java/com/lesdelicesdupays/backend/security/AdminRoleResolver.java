package com.lesdelicesdupays.backend.security;

import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;

/**
 * Résolution du rôle administrateur pour les routes réservées à l'admin.
 * <p>
 * Source de vérité = jeton JWT du personnel (StaffPrincipal) quand la sécurité est active
 * ({@code app.security.enabled=true}).
 * <p>
 * Tant que la sécurité est désactivée (développement, démonstration Postman), repli explicite sur
 * l'en-tête {@code X-Staff-Role: ADMIN}. Cet en-tête devra disparaître quand la sécurité sera activée.
 */
public final class AdminRoleResolver {

    private AdminRoleResolver() {
        // Classe utilitaire, pas d'instanciation
    }

    /**
     * Vérifie que l'appelant est administrateur.
     *
     * @param principal  le StaffPrincipal du contexte de sécurité (null si la sécurité est désactivée)
     * @param headerRole la valeur brute de l'en-tête X-Staff-Role (null en sécurité activée)
     * @throws ApiException 401 UNAUTHORIZED si aucun rôle n'est fourni (mode dev) ;
     *                      400 INVALID_PARAMETER si le rôle est mal formé ;
     *                      403 FORBIDDEN si le rôle n'est pas ADMIN.
     */
    public static void requireAdmin(StaffPrincipal principal, String headerRole) {
        if (principal != null) { // sécurité activée : le jeton vérifié fait foi
            if (principal.getRole() != Role.ADMIN) {
                throw new ApiException(ErrorCode.FORBIDDEN, "Accès réservé aux administrateurs.");
            }
            return;
        }
        if (headerRole == null || headerRole.isBlank()) {
            throw new ApiException(ErrorCode.UNAUTHORIZED,
                    "Rôle de l'administrateur manquant (en-tête X-Staff-Role: ADMIN en développement).");
        }
        final Role role;
        try {
            role = Role.valueOf(headerRole.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ApiException(ErrorCode.INVALID_PARAMETER, "Rôle inconnu : utilisez ADMIN.");
        }
        if (role != Role.ADMIN) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Accès réservé aux administrateurs.");
        }
    }
}

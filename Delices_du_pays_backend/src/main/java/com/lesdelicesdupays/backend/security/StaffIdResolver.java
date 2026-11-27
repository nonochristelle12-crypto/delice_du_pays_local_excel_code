package com.lesdelicesdupays.backend.security;

import java.util.UUID;

import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;

/**
 * Résolution de l'identifiant du membre du personnel pour les routes qui doivent tracer l'auteur
 * d'une action (acquittement d'un appel, proposition de menu, décision d'un admin).
 * <p>
 * Source de vérité = jeton JWT du personnel ({@link StaffPrincipal}) quand la sécurité est active.
 * Tant que la sécurité est désactivée (développement, démonstration Postman), repli explicite sur
 * l'en-tête {@code X-Staff-Id}. Cet en-tête devra disparaître quand la sécurité sera activée.
 */
public final class StaffIdResolver {

    private StaffIdResolver() {
        // Classe utilitaire, pas d'instanciation
    }

    /**
     * @param principal le StaffPrincipal du contexte de sécurité (null si la sécurité est désactivée)
     * @param headerId  la valeur brute de l'en-tête X-Staff-Id (null en sécurité activée)
     * @return l'identifiant du membre du personnel
     * @throws ApiException 401 UNAUTHORIZED si aucun identifiant n'est fourni (mode dev) ;
     *                      400 INVALID_PARAMETER si l'identifiant n'est pas un UUID valide.
     */
    public static UUID resolve(StaffPrincipal principal, String headerId) {
        if (principal != null) { // sécurité activée : le jeton vérifié fait foi
            return principal.getId();
        }
        if (headerId == null || headerId.isBlank()) {
            throw new ApiException(ErrorCode.UNAUTHORIZED,
                    "Identifiant du personnel manquant (en-tête X-Staff-Id en développement).");
        }
        try {
            return UUID.fromString(headerId.trim());
        } catch (IllegalArgumentException e) {
            throw new ApiException(ErrorCode.INVALID_PARAMETER,
                    "Identifiant du personnel invalide : un UUID est attendu.");
        }
    }
}

package com.lesdelicesdupays.backend.exception;

import org.springframework.http.HttpStatus;

/**
 * Codes d'erreur de l'API, chacun associé à son statut HTTP.
 */
public enum ErrorCode {

    // --- Ressources et routes
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND),        // plat, table, utilisateur ou commande introuvable
    ENDPOINT_NOT_FOUND(HttpStatus.NOT_FOUND),        // l'URL appelée n'existe pas

    // --- Requêtes invalides
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST),        // un champ du corps ne respecte pas les règles
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST),       // JSON illisible ou valeur inconnue
    INVALID_PARAMETER(HttpStatus.BAD_REQUEST),       // paramètre d'URL invalide (ex : UUID mal écrit)
    REASON_REQUIRED(HttpStatus.BAD_REQUEST),         // motif obligatoire (rejet, annulation) absent
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE),

    // --- Règles métier (la requête est correcte, mais l'état actuel l'interdit)
    INVALID_ORDER_TRANSITION(HttpStatus.CONFLICT),   // changement de statut interdit
    DUPLICATE_RESOURCE(HttpStatus.CONFLICT),         // valeur unique déjà utilisée (ex : numéro de table)
    DISH_UNAVAILABLE(HttpStatus.CONFLICT),           // plat indisponible
    TABLE_INACTIVE(HttpStatus.CONFLICT),             // table désactivée
    BUSINESS_RULE_VIOLATION(HttpStatus.CONFLICT),    // autre règle métier non respectée

    // --- Sécurité (utilisés quand Spring Security sera ajouté)
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED),           // non connecté ou jeton invalide
    FORBIDDEN(HttpStatus.FORBIDDEN),                 // connecté mais rôle insuffisant

    // --- Erreurs serveur
    DATABASE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus status; // statut HTTP associé à ce code

    ErrorCode(HttpStatus status) { // constructeur appelé pour chaque valeur ci-dessus
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
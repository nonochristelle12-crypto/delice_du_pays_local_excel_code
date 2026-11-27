package com.lesdelicesdupays.backend.exception;

import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import com.lesdelicesdupays.backend.dto.response.ErrorResponse;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Transforme toutes les erreurs de l'API en réponses JSON claires et uniformes.
 */
@RestControllerAdvice // s'applique à tous les controllers et écrit les réponses en JSON
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class); // journal des erreurs graves

    // Nos exceptions métier : le statut HTTP vient du code d'erreur
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApiException(ApiException ex, HttpServletRequest request) {
        return build(ex.getErrorCode(), ex.getMessage(), List.of(), request);
    }

    // Corps de requête invalide : une ligne de détail par champ en erreur
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + " : " + error.getDefaultMessage())
                .toList();
        return build(ErrorCode.VALIDATION_ERROR, "Certaines données sont invalides.", details, request);
    }

    // JSON mal formé, ou valeur inconnue pour un enum (ex : statut "TERMINE" qui n'existe pas)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return build(ErrorCode.MALFORMED_REQUEST,
                "Corps de la requête illisible : JSON mal formé ou valeur non reconnue.", List.of(), request);
    }

    // Paramètre d'URL de mauvais type (ex : /orders/abc au lieu d'un UUID)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return build(ErrorCode.INVALID_PARAMETER,
                "Le paramètre « " + ex.getName() + " » a une valeur invalide.", List.of(), request); // on ne renvoie plus la valeur saisie
    }

    // Paramètre d'URL obligatoire absent
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex, HttpServletRequest request) {
        return build(ErrorCode.INVALID_PARAMETER,
                "Le paramètre « " + ex.getParameterName() + " » est obligatoire.", List.of(), request);
    }

    // Mauvaise méthode HTTP (ex : GET sur une route qui n'accepte que POST)
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return build(ErrorCode.METHOD_NOT_ALLOWED,
                "La méthode " + ex.getMethod() + " n'est pas autorisée sur cette URL.", List.of(), request);
    }

    // Corps envoyé dans un format non pris en charge (on attend du JSON)
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        return build(ErrorCode.UNSUPPORTED_MEDIA_TYPE,
                "Format de contenu non pris en charge : envoyez du JSON (Content-Type: application/json).", List.of(), request);
    }

    // URL qui n'existe pas
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        return build(ErrorCode.ENDPOINT_NOT_FOUND, "Cette URL n'existe pas.", List.of(), request);
    }

    // Violation d'un index unique MongoDB (ex : deux tables avec le même numéro)
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateKey(DuplicateKeyException ex, HttpServletRequest request) {
        return build(ErrorCode.DUPLICATE_RESOURCE,
                "Cette valeur existe déjà", List.of(), request);
    }

    // Autres problèmes d'accès à MongoDB (base arrêtée, délai dépassé...)
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponse> handleDatabase(DataAccessException ex, HttpServletRequest request) {
        log.error("Erreur d'accès à la base de données", ex); // la trace complète reste dans les logs, jamais dans la réponse
        return build(ErrorCode.DATABASE_UNAVAILABLE,
                "La base de données est momentanément indisponible. Réessayez dans un instant.", List.of(), request);
    }

    // Filet de sécurité : toute erreur imprévue
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Erreur inattendue", ex);
        return build(ErrorCode.INTERNAL_ERROR, "Une erreur inattendue est survenue.", List.of(), request);
    }

    // Refus d'accès levé dans un controller ou un service : 403 clair
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return build(ErrorCode.FORBIDDEN, "Vous n'avez pas les droits nécessaires pour cette action.", List.of(), request);
    }

    // Authentification échouée dans un controller : 401 générique (aucune précision sur la cause)
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
        return build(ErrorCode.UNAUTHORIZED, "Authentification requise.", List.of(), request);
    }

    // Construit la réponse JSON uniforme à partir d'un code d'erreur
    private ResponseEntity<ErrorResponse> build(ErrorCode code, String message, List<String> details, HttpServletRequest request) {
        ErrorResponse body = new ErrorResponse(
                Instant.now(),
                code.getStatus().value(), // 404, 409...
                code.name(),              // ex : "INVALID_ORDER_TRANSITION"
                message,
                request.getRequestURI(),
                details);
        return ResponseEntity.status(code.getStatus()).body(body);
    }
}
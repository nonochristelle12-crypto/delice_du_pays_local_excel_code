package com.lesdelicesdupays.backend.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.lesdelicesdupays.backend.dto.response.ErrorResponse;

/**
 * Vérifie la correspondance entre les exceptions et les codes/statuts HTTP standardisés de l'API.
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/test");

    @Test
    @DisplayName("Les codes métier produisent le statut HTTP attendu et un corps uniforme")
    void codesMetier() {
        assertCode(ErrorCode.RESOURCE_NOT_FOUND, 404);
        assertCode(ErrorCode.ENDPOINT_NOT_FOUND, 404);
        assertCode(ErrorCode.VALIDATION_ERROR, 400);
        assertCode(ErrorCode.INVALID_PARAMETER, 400);
        assertCode(ErrorCode.REASON_REQUIRED, 400);
        assertCode(ErrorCode.INVALID_ORDER_TRANSITION, 409);
        assertCode(ErrorCode.DUPLICATE_RESOURCE, 409);
        assertCode(ErrorCode.BUSINESS_RULE_VIOLATION, 409);
        assertCode(ErrorCode.UNAUTHORIZED, 401);
        assertCode(ErrorCode.FORBIDDEN, 403);
        assertCode(ErrorCode.DATABASE_UNAVAILABLE, 503);
        assertCode(ErrorCode.INTERNAL_ERROR, 500);
    }

    @Test
    @DisplayName("Une exception imprévue renvoie 500 INTERNAL_ERROR sans détail technique")
    void erreurInattendue() {
        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(
                new IllegalStateException("détail interne à ne pas exposer"), request);

        assertEquals(500, response.getStatusCode().value());
        assertEquals("INTERNAL_ERROR", response.getBody().code());
        assertEquals("Une erreur inattendue est survenue.", response.getBody().message());
    }

    @Test
    @DisplayName("Une violation d'index unique renvoie 409 DUPLICATE_RESOURCE")
    void indexUnique() {
        ResponseEntity<ErrorResponse> response = handler.handleDuplicateKey(
                new DuplicateKeyException("E11000 duplicate key"), request);

        assertEquals(409, response.getStatusCode().value());
        assertEquals("DUPLICATE_RESOURCE", response.getBody().code());
    }

    @Test
    @DisplayName("Une URL inconnue renvoie 404 ENDPOINT_NOT_FOUND")
    void urlInconnue() {
        ResponseEntity<ErrorResponse> response = handler.handleNoResource(
                new NoResourceFoundException(HttpMethod.GET, "/api/inconnue", "inconnue"), request);

        assertEquals(404, response.getStatusCode().value());
        assertEquals("ENDPOINT_NOT_FOUND", response.getBody().code());
    }

    @Test
    @DisplayName("Un paramètre d'URL mal typé renvoie 400 INVALID_PARAMETER")
    void parametreMalType() {
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "abc", java.util.UUID.class, "id", null, new IllegalArgumentException("UUID invalide"));

        ResponseEntity<ErrorResponse> response = handler.handleTypeMismatch(ex, request);

        assertEquals(400, response.getStatusCode().value());
        assertEquals("INVALID_PARAMETER", response.getBody().code());
        assertTrue(response.getBody().message().contains("id"));
    }

    @Test
    @DisplayName("Une validation de corps renvoie 400 VALIDATION_ERROR avec un détail par champ")
    void validationCorps() {
        BindingResult bindingResult = mock(BindingResult.class);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(
                new FieldError("loginRequest", "email", "L'email n'est pas valide.")));
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<ErrorResponse> response = handler.handleValidation(ex, request);

        assertEquals(400, response.getStatusCode().value());
        assertEquals("VALIDATION_ERROR", response.getBody().code());
        assertEquals(1, response.getBody().details().size());
        assertTrue(response.getBody().details().get(0).startsWith("email : "));
    }

    @Test
    @DisplayName("Un refus d'accès renvoie 403 FORBIDDEN")
    void accesRefuse() {
        ResponseEntity<ErrorResponse> response = handler.handleAccessDenied(
                new AccessDeniedException("interdit"), request);

        assertEquals(403, response.getStatusCode().value());
        assertEquals("FORBIDDEN", response.getBody().code());
    }

    @Test
    @DisplayName("Une authentification échouée renvoie 401 UNAUTHORIZED générique")
    void authentificationEchouee() {
        ResponseEntity<ErrorResponse> response = handler.handleAuthentication(
                new BadCredentialsException("mauvais mot de passe"), request);

        assertEquals(401, response.getStatusCode().value());
        assertEquals("UNAUTHORIZED", response.getBody().code());
        assertFalse(response.getBody().message().contains("mot de passe"));
    }

    @Test
    @DisplayName("Le corps d'erreur expose le chemin appelé et une liste de détails vide par défaut")
    void corpsUniforme() {
        ResponseEntity<ErrorResponse> response = handler.handleApiException(
                new ApiException(ErrorCode.RESOURCE_NOT_FOUND, "Introuvable"), request);

        ErrorResponse body = response.getBody();
        assertEquals("/api/test", body.path());
        assertEquals(404, body.status());
        assertEquals("RESOURCE_NOT_FOUND", body.code());
        assertEquals("Introuvable", body.message());
        assertTrue(body.details().isEmpty());
        assertTrue(body.timestamp() != null);
    }

    private void assertCode(ErrorCode code, int expectedStatus) {
        ResponseEntity<ErrorResponse> response = handler.handleApiException(
                new ApiException(code, "message"), request);
        assertEquals(expectedStatus, response.getStatusCode().value(), code.name());
        assertEquals(code.name(), response.getBody().code(), code.name());
    }
}

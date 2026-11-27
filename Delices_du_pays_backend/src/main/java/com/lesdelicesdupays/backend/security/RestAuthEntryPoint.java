package com.lesdelicesdupays.backend.security;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import com.lesdelicesdupays.backend.exception.ErrorCode;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Réponse 401 : appel d'une route protégée sans jeton valide.
 */
@Component
public class RestAuthEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        // Même message pour « pas de jeton », « jeton expiré » et « jeton falsifié »
        SecurityErrorWriter.write(request, response, ErrorCode.UNAUTHORIZED,
                "Authentification requise : connectez-vous pour accéder à cette ressource.");
    }
}
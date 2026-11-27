package com.lesdelicesdupays.backend.security;

import java.io.IOException;
import java.time.Instant;

import org.springframework.http.MediaType;

import com.lesdelicesdupays.backend.exception.ErrorCode;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Écrit une réponse d'erreur JSON au format ErrorResponse, depuis un filtre ou un handler de sécurité.
 */
final class SecurityErrorWriter {

    private SecurityErrorWriter() {
    }

    static void write(HttpServletRequest request, HttpServletResponse response, ErrorCode code, String message)
            throws IOException {
        response.setStatus(code.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        String json = "{\"timestamp\":\"" + Instant.now() + "\","
                + "\"status\":" + code.getStatus().value() + ","
                + "\"code\":\"" + code.name() + "\","
                + "\"message\":\"" + escape(message) + "\","
                + "\"path\":\"" + escape(request.getRequestURI()) + "\","
                + "\"details\":[]}";
        response.getWriter().write(json);
    }

    // Neutralise les caractères qui casseraient le JSON (l'URL vient de l'appelant : on ne lui fait pas confiance)
    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replaceAll("\\p{Cntrl}", " ");
    }
}
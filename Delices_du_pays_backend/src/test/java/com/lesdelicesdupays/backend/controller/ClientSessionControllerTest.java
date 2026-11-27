package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.lesdelicesdupays.backend.dto.request.OpenSessionRequest;
import com.lesdelicesdupays.backend.dto.response.ClientSessionResponse;
import com.lesdelicesdupays.backend.dto.response.OpenSessionResponse;
import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.service.interfaces.ClientSessionService;

/**
 * Tests HTTP des sessions client : ouverture (le jeton n'est renvoyé qu'ici) et authentification.
 */
class ClientSessionControllerTest {

    private ClientSessionService sessionService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        sessionService = mock(ClientSessionService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new ClientSessionController(sessionService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /open renvoie 200 avec le jeton et la table")
    void ouvertureSession() throws Exception {
        UUID sessionId = UUID.randomUUID();
        UUID tableId = UUID.randomUUID();
        when(sessionService.openSession(any(OpenSessionRequest.class))).thenReturn(
                new OpenSessionResponse(sessionId, "jeton-secret", tableId, Instant.now()));

        mockMvc.perform(post("/api/client/session/open")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tableNumber\":4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sessionId.toString()))
                .andExpect(jsonPath("$.token").value("jeton-secret"))
                .andExpect(jsonPath("$.tableId").value(tableId.toString()));
    }

    @Test
    @DisplayName("POST /open avec un numéro de table invalide renvoie 400")
    void ouvertureNumeroInvalide() throws Exception {
        mockMvc.perform(post("/api/client/session/open")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tableNumber\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(sessionService);
    }

    @Test
    @DisplayName("GET /authenticate renvoie la session sans exposer le jeton")
    void authentification() throws Exception {
        UUID sessionId = UUID.randomUUID();
        when(sessionService.authenticate("jeton")).thenReturn(new ClientSessionResponse(
                sessionId, UUID.randomUUID(), SessionStatus.ACTIVE, Instant.now(), Instant.now()));

        mockMvc.perform(get("/api/client/session/authenticate").param("token", "jeton"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sessionId.toString()))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    @DisplayName("GET /authenticate sans jeton renvoie 400 (paramètre obligatoire)")
    void authentificationSansJeton() throws Exception {
        mockMvc.perform(get("/api/client/session/authenticate"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verifyNoInteractions(sessionService);
    }
}

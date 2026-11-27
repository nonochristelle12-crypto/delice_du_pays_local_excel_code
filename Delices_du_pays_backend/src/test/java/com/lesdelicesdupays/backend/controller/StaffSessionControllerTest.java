package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.lesdelicesdupays.backend.dto.response.ClientSessionResponse;
import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.service.interfaces.ClientSessionService;

/**
 * Tests HTTP des sessions vues par le personnel (serveur uniquement) : liste, paiement, réinitialisation.
 */
class StaffSessionControllerTest {

    private ClientSessionService sessionService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        sessionService = mock(ClientSessionService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new StaffSessionController(sessionService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @Test
    @DisplayName("Le serveur liste les sessions actives")
    void serveurListe() throws Exception {
        when(sessionService.listActiveSessions(isNull())).thenReturn(List.of(session(SessionStatus.ACTIVE)));

        mockMvc.perform(get("/api/staff/sessions").header("X-Staff-Role", "SERVER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));
    }

    @Test
    @DisplayName("Le serveur filtre les sessions par table")
    void serveurFiltreParTable() throws Exception {
        UUID tableId = UUID.randomUUID();
        when(sessionService.listActiveSessions(tableId)).thenReturn(List.of());

        mockMvc.perform(get("/api/staff/sessions")
                        .header("X-Staff-Role", "SERVER")
                        .param("tableId", tableId.toString()))
                .andExpect(status().isOk());

        verify(sessionService).listActiveSessions(tableId);
    }

    @Test
    @DisplayName("Un cuisinier n'accède pas aux sessions (403)")
    void cuisinierRefuse() throws Exception {
        mockMvc.perform(get("/api/staff/sessions").header("X-Staff-Role", "COOK"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(sessionService);
    }

    @Test
    @DisplayName("Sans rôle, les sessions sont refusées (401)")
    void sansRole() throws Exception {
        mockMvc.perform(get("/api/staff/sessions"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(sessionService);
    }

    @Test
    @DisplayName("Le serveur valide le paiement d'une session")
    void serveurValidePaiement() throws Exception {
        UUID sessionId = UUID.randomUUID();
        when(sessionService.validatePayment(sessionId)).thenReturn(session(SessionStatus.CLOSED));

        mockMvc.perform(post("/api/staff/sessions/{id}/payment", sessionId)
                        .header("X-Staff-Role", "SERVER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    @DisplayName("Le serveur réinitialise une session")
    void serveurReinitialise() throws Exception {
        UUID sessionId = UUID.randomUUID();
        when(sessionService.resetSession(sessionId)).thenReturn(session(SessionStatus.CLOSED));

        mockMvc.perform(post("/api/staff/sessions/{id}/reset", sessionId)
                        .header("X-Staff-Role", "SERVER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    @DisplayName("Un cuisinier ne peut pas valider un paiement (403)")
    void cuisinierNeValidePasPaiement() throws Exception {
        mockMvc.perform(post("/api/staff/sessions/{id}/payment", UUID.randomUUID())
                        .header("X-Staff-Role", "COOK"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(sessionService);
    }

    @Test
    @DisplayName("Un admin ne peut pas réinitialiser une session (403)")
    void adminNeReinitialisePas() throws Exception {
        mockMvc.perform(post("/api/staff/sessions/{id}/reset", UUID.randomUUID())
                        .header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(sessionService);
    }

    @Test
    @DisplayName("Le paiement d'une session inconnue renvoie 404")
    void paiementSessionInconnue() throws Exception {
        UUID sessionId = UUID.randomUUID();
        when(sessionService.validatePayment(sessionId))
                .thenThrow(new ApiException(ErrorCode.RESOURCE_NOT_FOUND, "Session inconnue."));

        mockMvc.perform(post("/api/staff/sessions/{id}/payment", sessionId)
                        .header("X-Staff-Role", "SERVER"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    @DisplayName("Le paiement d'une session déjà fermée renvoie 409")
    void paiementSessionDejaFermee() throws Exception {
        UUID sessionId = UUID.randomUUID();
        when(sessionService.validatePayment(sessionId))
                .thenThrow(new ApiException(ErrorCode.BUSINESS_RULE_VIOLATION, "Session déjà fermée."));

        mockMvc.perform(post("/api/staff/sessions/{id}/payment", sessionId)
                        .header("X-Staff-Role", "SERVER"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"));
    }

    private static ClientSessionResponse session(SessionStatus status) {
        return new ClientSessionResponse(UUID.randomUUID(), UUID.randomUUID(), status,
                Instant.now(), Instant.now());
    }
}

package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import com.lesdelicesdupays.backend.dto.response.ServerCallResponse;
import com.lesdelicesdupays.backend.enums.CallStatus;
import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.service.interfaces.ClientSessionService;
import com.lesdelicesdupays.backend.service.interfaces.ServerCallService;

/**
 * Tests HTTP des appels serveur (bip) : le client appelle, le serveur acquitte.
 */
class ServerCallControllerTest {

    private static final String SERVER_ID = "00000000-0000-0000-0008-000000000002";

    private ServerCallService serverCallService;
    private ClientSessionService clientSessionService;
    private MockMvc mockMvc;
    private UUID sessionId;

    @BeforeEach
    void setUp() {
        serverCallService = mock(ServerCallService.class);
        clientSessionService = mock(ClientSessionService.class);
        sessionId = UUID.randomUUID();
        when(clientSessionService.authenticate("jeton")).thenReturn(new ClientSessionResponse(
                sessionId, UUID.randomUUID(), SessionStatus.ACTIVE, Instant.now(), Instant.now()));
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new ServerCallController(serverCallService, clientSessionService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @Test
    @DisplayName("Le client appelle le serveur avec son jeton")
    void clientAppelle() throws Exception {
        when(serverCallService.callServer(sessionId)).thenReturn(call(CallStatus.PENDING));

        mockMvc.perform(post("/api/client/calls").header("Authorization", "Bearer jeton"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    @DisplayName("Le client sans jeton reçoit 401")
    void clientSansJeton() throws Exception {
        mockMvc.perform(post("/api/client/calls"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(serverCallService);
    }

    @Test
    @DisplayName("Le serveur liste les appels en attente")
    void serveurListe() throws Exception {
        when(serverCallService.listPendingCalls()).thenReturn(List.of(call(CallStatus.PENDING)));

        mockMvc.perform(get("/api/staff/calls").header("X-Staff-Role", "SERVER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    @DisplayName("Un cuisinier n'accède pas aux appels (403)")
    void cuisinierRefuse() throws Exception {
        mockMvc.perform(get("/api/staff/calls").header("X-Staff-Role", "COOK"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(serverCallService);
    }

    @Test
    @DisplayName("Sans rôle, la liste des appels est refusée (401)")
    void sansRole() throws Exception {
        mockMvc.perform(get("/api/staff/calls"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Le serveur acquitte un appel, l'identité est tracée")
    void serveurAcquitte() throws Exception {
        UUID callId = UUID.randomUUID();
        when(serverCallService.acknowledge(eq(callId), eq(UUID.fromString(SERVER_ID))))
                .thenReturn(call(CallStatus.ACKNOWLEDGED));

        mockMvc.perform(patch("/api/staff/calls/{id}/acknowledge", callId)
                        .header("X-Staff-Role", "SERVER")
                        .header("X-Staff-Id", SERVER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACKNOWLEDGED"));
    }

    @Test
    @DisplayName("Acquitter sans identité de serveur renvoie 401")
    void acquittementSansIdentite() throws Exception {
        mockMvc.perform(patch("/api/staff/calls/{id}/acknowledge", UUID.randomUUID())
                        .header("X-Staff-Role", "SERVER"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(serverCallService);
    }

    @Test
    @DisplayName("Un admin n'accède pas à la liste des appels (403)")
    void adminRefuseListe() throws Exception {
        mockMvc.perform(get("/api/staff/calls").header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(serverCallService);
    }

    @Test
    @DisplayName("Un cuisinier ne peut pas acquitter un appel (403)")
    void cuisinierNacquittePas() throws Exception {
        mockMvc.perform(patch("/api/staff/calls/{id}/acknowledge", UUID.randomUUID())
                        .header("X-Staff-Role", "COOK")
                        .header("X-Staff-Id", SERVER_ID))
                .andExpect(status().isForbidden());

        verifyNoInteractions(serverCallService);
    }

    @Test
    @DisplayName("Acquitter un appel inconnu renvoie 404")
    void acquittementAppelInconnu() throws Exception {
        UUID callId = UUID.randomUUID();
        when(serverCallService.acknowledge(eq(callId), eq(UUID.fromString(SERVER_ID))))
                .thenThrow(new ApiException(ErrorCode.RESOURCE_NOT_FOUND, "Appel inconnu."));

        mockMvc.perform(patch("/api/staff/calls/{id}/acknowledge", callId)
                        .header("X-Staff-Role", "SERVER")
                        .header("X-Staff-Id", SERVER_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    private static ServerCallResponse call(CallStatus status) {
        return new ServerCallResponse(UUID.randomUUID(), UUID.randomUUID(), 3, status, Instant.now(),
                status == CallStatus.ACKNOWLEDGED ? Instant.now() : null,
                status == CallStatus.ACKNOWLEDGED ? UUID.randomUUID() : null);
    }
}

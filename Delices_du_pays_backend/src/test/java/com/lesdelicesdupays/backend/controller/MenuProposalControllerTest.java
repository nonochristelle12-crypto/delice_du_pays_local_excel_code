package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.lesdelicesdupays.backend.dto.request.MenuProposalRequest;
import com.lesdelicesdupays.backend.dto.request.ReviewProposalRequest;
import com.lesdelicesdupays.backend.dto.response.MenuProposalResponse;
import com.lesdelicesdupays.backend.enums.MenuEntityType;
import com.lesdelicesdupays.backend.enums.ProposalAction;
import com.lesdelicesdupays.backend.enums.ProposalStatus;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.service.interfaces.MenuProposalService;

/**
 * Tests HTTP des propositions de menu : le cuisinier propose, l'admin décide.
 */
class MenuProposalControllerTest {

    private static final String COOK_ID = "00000000-0000-0000-0008-000000000004";
    private static final String ADMIN_ID = "00000000-0000-0000-0008-000000000001";

    private MenuProposalService proposalService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        proposalService = mock(MenuProposalService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new MenuProposalController(proposalService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @Test
    @DisplayName("Un cuisinier soumet une proposition (200)")
    void cuisinierSoumet() throws Exception {
        when(proposalService.submit(eq(UUID.fromString(COOK_ID)), any(MenuProposalRequest.class)))
                .thenReturn(proposal(UUID.randomUUID(), UUID.fromString(COOK_ID), ProposalStatus.PENDING));

        mockMvc.perform(post("/api/staff/menu-proposals")
                        .header("X-Staff-Role", "COOK")
                        .header("X-Staff-Id", COOK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"CREATE\",\"entityType\":\"DISH\",\"payload\":{\"name\":\"Plat du jour\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.proposedBy").value(COOK_ID));
    }

    @Test
    @DisplayName("Un serveur ne peut pas proposer (403)")
    void serveurNeProposePas() throws Exception {
        mockMvc.perform(post("/api/staff/menu-proposals")
                        .header("X-Staff-Role", "SERVER")
                        .header("X-Staff-Id", COOK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"CREATE\",\"entityType\":\"DISH\",\"payload\":{}}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(proposalService);
    }

    @Test
    @DisplayName("Sans rôle, la proposition est refusée (401)")
    void sansRole() throws Exception {
        mockMvc.perform(post("/api/staff/menu-proposals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"CREATE\",\"entityType\":\"DISH\"}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(proposalService);
    }

    @Test
    @DisplayName("Une proposition sans action est refusée (400)")
    void propositionInvalide() throws Exception {
        mockMvc.perform(post("/api/staff/menu-proposals")
                        .header("X-Staff-Role", "COOK")
                        .header("X-Staff-Id", COOK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"entityType\":\"DISH\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Le cuisinier ne voit pas la proposition d'un autre cuisinier (404)")
    void propositionDAutruiMasquee() throws Exception {
        UUID proposalId = UUID.randomUUID();
        when(proposalService.getProposal(proposalId))
                .thenReturn(proposal(proposalId, UUID.randomUUID(), ProposalStatus.PENDING));

        mockMvc.perform(get("/api/staff/menu-proposals/{id}", proposalId)
                        .header("X-Staff-Role", "COOK")
                        .header("X-Staff-Id", COOK_ID))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("L'admin liste la file des propositions en attente")
    void adminListe() throws Exception {
        when(proposalService.listPending()).thenReturn(List.of(
                proposal(UUID.randomUUID(), UUID.fromString(COOK_ID), ProposalStatus.PENDING)));

        mockMvc.perform(get("/api/admin/menu-proposals").header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    @DisplayName("Un cuisinier n'accède pas à la file admin (403)")
    void cuisinierRefuseSurAdmin() throws Exception {
        mockMvc.perform(get("/api/admin/menu-proposals").header("X-Staff-Role", "COOK"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("L'admin approuve une proposition")
    void adminApprouve() throws Exception {
        UUID proposalId = UUID.randomUUID();
        when(proposalService.review(eq(proposalId), eq(UUID.fromString(ADMIN_ID)), any(ReviewProposalRequest.class)))
                .thenReturn(proposal(proposalId, UUID.fromString(COOK_ID), ProposalStatus.PUBLISHED));

        mockMvc.perform(post("/api/admin/menu-proposals/{id}/review", proposalId)
                        .header("X-Staff-Role", "ADMIN")
                        .header("X-Staff-Id", ADMIN_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
    }

    @Test
    @DisplayName("L'admin sans décision explicite est refusé (400)")
    void decisionObligatoire() throws Exception {
        mockMvc.perform(post("/api/admin/menu-proposals/{id}/review", UUID.randomUUID())
                        .header("X-Staff-Role", "ADMIN")
                        .header("X-Staff-Id", ADMIN_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    private static MenuProposalResponse proposal(UUID id, UUID cookId, ProposalStatus status) {
        return new MenuProposalResponse(id, ProposalAction.CREATE, MenuEntityType.DISH, null,
                Map.of("name", "Plat du jour"), status, null, cookId, null, Instant.now(), null);
    }
}

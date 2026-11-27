package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.lesdelicesdupays.backend.dto.response.StatisticsResponse;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.service.interfaces.StatisticsService;

/**
 * Tests HTTP des statistiques admin : période obligatoire et rôle admin.
 */
class StatisticsControllerTest {

    private StatisticsService statisticsService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        statisticsService = mock(StatisticsService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new StatisticsController(statisticsService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @Test
    @DisplayName("L'admin obtient les statistiques de la période")
    void adminStatistiques() throws Exception {
        Instant from = Instant.parse("2026-11-01T00:00:00Z");
        Instant to = Instant.parse("2026-11-22T00:00:00Z");
        when(statisticsService.getStatistics(from, to)).thenReturn(new StatisticsResponse(
                from, to, 12, 10, 240L, 1, 1, new BigDecimal("75000"),
                List.of(new StatisticsResponse.DishSales(UUID.randomUUID(), "Poulet DG", 7))));

        mockMvc.perform(get("/api/admin/statistics")
                        .header("X-Staff-Role", "ADMIN")
                        .param("from", "2026-11-01T00:00:00Z")
                        .param("to", "2026-11-22T00:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOrders").value(12))
                .andExpect(jsonPath("$.averagePreparationSeconds").value(240))
                .andExpect(jsonPath("$.topDishes[0].dishName").value("Poulet DG"));
    }

    @Test
    @DisplayName("Une période absente renvoie 400")
    void periodeAbsente() throws Exception {
        mockMvc.perform(get("/api/admin/statistics").header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verifyNoInteractions(statisticsService);
    }

    @Test
    @DisplayName("Une date invalide renvoie 400")
    void dateInvalide() throws Exception {
        mockMvc.perform(get("/api/admin/statistics")
                        .header("X-Staff-Role", "ADMIN")
                        .param("from", "hier")
                        .param("to", "demain"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(statisticsService);
    }

    @Test
    @DisplayName("Sans rôle, les statistiques sont refusées (401)")
    void sansRole() throws Exception {
        mockMvc.perform(get("/api/admin/statistics")
                        .param("from", "2026-11-01T00:00:00Z")
                        .param("to", "2026-11-22T00:00:00Z"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(statisticsService);
    }

    @Test
    @DisplayName("Un serveur n'accède pas aux statistiques (403)")
    void serveurRefuse() throws Exception {
        mockMvc.perform(get("/api/admin/statistics")
                        .header("X-Staff-Role", "SERVER")
                        .param("from", "2026-11-01T00:00:00Z")
                        .param("to", "2026-11-22T00:00:00Z"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(statisticsService);
    }

    @Test
    @DisplayName("Le service est appelé avec la période demandée")
    void periodeTransmise() throws Exception {
        when(statisticsService.getStatistics(any(), any())).thenReturn(new StatisticsResponse(
                Instant.now(), Instant.now(), 0, 0, null, 0, 0, BigDecimal.ZERO, List.of()));

        mockMvc.perform(get("/api/admin/statistics")
                        .header("X-Staff-Role", "ADMIN")
                        .param("from", "2026-11-01T00:00:00Z")
                        .param("to", "2026-11-22T00:00:00Z"))
                .andExpect(status().isOk());

        verify(statisticsService).getStatistics(
                Instant.parse("2026-11-01T00:00:00Z"), Instant.parse("2026-11-22T00:00:00Z"));
    }
}

package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.lesdelicesdupays.backend.dto.request.ChangeStatusRequest;
import com.lesdelicesdupays.backend.dto.response.OrderItemResponse;
import com.lesdelicesdupays.backend.dto.response.OrderResponse;
import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.service.interfaces.OrderService;

/**
 * Tests HTTP de la transition de statut d'une commande par le personnel.
 */
class StaffOrderControllerTest {

    private OrderService orderService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        orderService = mock(OrderService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new StaffOrderController(orderService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @Test
    @DisplayName("Le serveur envoie une commande en cuisine")
    void serveurEnvoieEnCuisine() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(orderService.changeStatus(eq(orderId), any(ChangeStatusRequest.class), eq(Role.SERVER)))
                .thenReturn(order(orderId, OrderStatus.SENT_TO_KITCHEN));

        mockMvc.perform(patch("/api/staff/orders/{id}/status", orderId)
                        .header("X-Staff-Role", "SERVER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SENT_TO_KITCHEN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENT_TO_KITCHEN"));
    }

    @Test
    @DisplayName("Le cuisinier termine une commande")
    void cuisinierTermine() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(orderService.changeStatus(eq(orderId), any(ChangeStatusRequest.class), eq(Role.COOK)))
                .thenReturn(order(orderId, OrderStatus.COMPLETED));

        mockMvc.perform(patch("/api/staff/orders/{id}/status", orderId)
                        .header("X-Staff-Role", "COOK")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    @DisplayName("Sans rôle, la transition est refusée (401)")
    void sansRole() throws Exception {
        mockMvc.perform(patch("/api/staff/orders/{id}/status", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PREPARING\"}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderService);
    }

    @Test
    @DisplayName("Un rôle inconnu renvoie 400")
    void roleInconnu() throws Exception {
        mockMvc.perform(patch("/api/staff/orders/{id}/status", UUID.randomUUID())
                        .header("X-Staff-Role", "MANAGER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PREPARING\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(orderService);
    }

    @Test
    @DisplayName("L'admin ne pilote pas les commandes (403)")
    void adminRefuse() throws Exception {
        mockMvc.perform(patch("/api/staff/orders/{id}/status", UUID.randomUUID())
                        .header("X-Staff-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PREPARING\"}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(orderService);
    }

    @Test
    @DisplayName("Un statut absent est refusé (400)")
    void statutAbsent() throws Exception {
        mockMvc.perform(patch("/api/staff/orders/{id}/status", UUID.randomUUID())
                        .header("X-Staff-Role", "SERVER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Un rejet sans motif est refusé (400 REASON_REQUIRED)")
    void rejetSansMotif() throws Exception {
        when(orderService.changeStatus(any(), any(ChangeStatusRequest.class), any()))
                .thenThrow(new ApiException(ErrorCode.REASON_REQUIRED, "Le motif de rejet est obligatoire."));

        mockMvc.perform(patch("/api/staff/orders/{id}/status", UUID.randomUUID())
                        .header("X-Staff-Role", "SERVER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
    }

    @Test
    @DisplayName("Une transition interdite renvoie 409")
    void transitionInterdite() throws Exception {
        when(orderService.changeStatus(any(), any(ChangeStatusRequest.class), any()))
                .thenThrow(new ApiException(ErrorCode.INVALID_ORDER_TRANSITION, "Transition interdite."));

        mockMvc.perform(patch("/api/staff/orders/{id}/status", UUID.randomUUID())
                        .header("X-Staff-Role", "COOK")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PENDING\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_ORDER_TRANSITION"));
    }

    private static OrderResponse order(UUID orderId, OrderStatus status) {
        return new OrderResponse(orderId, UUID.randomUUID(), 4, UUID.randomUUID(), status,
                null, List.of(new OrderItemResponse(UUID.randomUUID(), UUID.randomUUID(), List.of(), List.of(), 1,
                        new BigDecimal("5000"), null, false, null)),
                null, null, new BigDecimal("5000"), Instant.now(), Instant.now());
    }
}

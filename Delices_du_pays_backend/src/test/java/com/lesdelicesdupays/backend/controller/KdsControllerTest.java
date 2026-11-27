package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.lesdelicesdupays.backend.dto.response.OrderResponse;
import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.exception.ResourceNotFoundException;
import com.lesdelicesdupays.backend.model.User;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.service.interfaces.OrderService;

/**
 * Tests HTTP du KDS sans contexte Spring ni MongoDB : codes de statut, contrats et autorisations par rôle.
 */
class KdsControllerTest {

    private OrderService orderService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        orderService = mock(OrderService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new KdsController(orderService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("GET /orders avec X-Staff-Role: COOK renvoie 200 et la file cuisine")
    void fileCuisineAvecRoleHeader() throws Exception {
        when(orderService.listOrders(null, Role.COOK)).thenReturn(List.of());

        mockMvc.perform(get("/api/staff/kds/orders").header("X-Staff-Role", "COOK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        verify(orderService).listOrders(null, Role.COOK);
    }

    @Test
    @DisplayName("GET /orders sans rôle renvoie 401 UNAUTHORIZED")
    void roleManquantRenvoie401() throws Exception {
        mockMvc.perform(get("/api/staff/kds/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        verifyNoInteractions(orderService);
    }

    @Test
    @DisplayName("GET /orders avec un rôle inconnu renvoie 400 INVALID_PARAMETER")
    void roleInconnuRenvoie400() throws Exception {
        mockMvc.perform(get("/api/staff/kds/orders").header("X-Staff-Role", "CHEF"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verifyNoInteractions(orderService);
    }

    @Test
    @DisplayName("GET /orders avec le rôle ADMIN renvoie 403 FORBIDDEN")
    void adminRefuseSurLeKds() throws Exception {
        mockMvc.perform(get("/api/staff/kds/orders").header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        verifyNoInteractions(orderService);
    }

    @Test
    @DisplayName("Le jeton authentifié fait foi et ignore l'en-tête X-Staff-Role")
    void principalPrioritaireSurLeHeader() throws Exception {
        StaffPrincipal principal = principal(Role.COOK);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        when(orderService.listOrders(eq(OrderStatus.SENT_TO_KITCHEN), eq(Role.COOK))).thenReturn(List.of());

        mockMvc.perform(get("/api/staff/kds/orders")
                        .param("status", "SENT_TO_KITCHEN")
                        .header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isOk());

        verify(orderService).listOrders(OrderStatus.SENT_TO_KITCHEN, Role.COOK);
    }

    @Test
    @DisplayName("GET /orders/{id} d'une commande invisible renvoie 404 RESOURCE_NOT_FOUND")
    void commandeInvisibleRenvoie404() throws Exception {
        UUID id = UUID.randomUUID();
        when(orderService.getOrder(id, Role.COOK)).thenThrow(new ResourceNotFoundException("Commande", id));

        mockMvc.perform(get("/api/staff/kds/orders/{id}", id).header("X-Staff-Role", "COOK"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    @DisplayName("GET /orders/{id} renvoie la commande au format JSON attendu")
    void detailCommande() throws Exception {
        UUID id = UUID.randomUUID();
        OrderResponse response = new OrderResponse(id, UUID.randomUUID(), 7, null, OrderStatus.PREPARING,
                null, List.of(), null, null, null, null, null);
        when(orderService.getOrder(any(UUID.class), eq(Role.COOK))).thenReturn(response);

        mockMvc.perform(get("/api/staff/kds/orders/{id}", id).header("X-Staff-Role", "COOK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.tableNumber").value(7))
                .andExpect(jsonPath("$.status").value("PREPARING"));
    }

    private static StaffPrincipal principal(Role role) {
        return new StaffPrincipal(new User("staff@lesdelicesdupays.cm", "hash", "Staff", role));
    }
}

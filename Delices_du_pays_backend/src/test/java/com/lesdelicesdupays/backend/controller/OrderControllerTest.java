package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

import com.lesdelicesdupays.backend.dto.request.CancelItemRequest;
import com.lesdelicesdupays.backend.dto.request.ModifyOrderRequest;
import com.lesdelicesdupays.backend.dto.response.ClientSessionResponse;
import com.lesdelicesdupays.backend.dto.response.OrderItemResponse;
import com.lesdelicesdupays.backend.dto.response.OrderResponse;
import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.service.interfaces.ClientSessionService;
import com.lesdelicesdupays.backend.service.interfaces.OrderService;

/**
 * Tests HTTP de la consultation, modification et annulation de commandes.
 */
class OrderControllerTest {

    private OrderService orderService;
    private ClientSessionService clientSessionService;
    private MockMvc mockMvc;
    private UUID sessionId;

    @BeforeEach
    void setUp() {
        orderService = mock(OrderService.class);
        clientSessionService = mock(ClientSessionService.class);
        sessionId = UUID.randomUUID();
        when(clientSessionService.authenticate("jeton")).thenReturn(new ClientSessionResponse(
                sessionId, UUID.randomUUID(), SessionStatus.ACTIVE, Instant.now(), Instant.now()));
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderController(orderService, clientSessionService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @Test
    @DisplayName("Le client liste ses commandes avec son jeton")
    void clientListe() throws Exception {
        when(orderService.listClientOrders(sessionId)).thenReturn(List.of(order(UUID.randomUUID())));

        mockMvc.perform(get("/api/client/orders").header("Authorization", "Bearer jeton"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].tableNumber").value(4));
    }

    @Test
    @DisplayName("Le client sans jeton reçoit 401")
    void clientSansJeton() throws Exception {
        mockMvc.perform(get("/api/client/orders"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderService);
    }

    @Test
    @DisplayName("Le client consulte le détail d'une de ses commandes")
    void clientDetail() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(orderService.getClientOrder(sessionId, orderId)).thenReturn(order(orderId));

        mockMvc.perform(get("/api/client/orders/{id}", orderId).header("Authorization", "Bearer jeton"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId.toString()));

        verify(orderService).getClientOrder(sessionId, orderId);
    }

    @Test
    @DisplayName("Le détail d'une commande d'une autre session renvoie 404")
    void clientDetailInconnu() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(orderService.getClientOrder(sessionId, orderId))
                .thenThrow(new ApiException(ErrorCode.RESOURCE_NOT_FOUND, "Commande inconnue."));

        mockMvc.perform(get("/api/client/orders/{id}", orderId).header("Authorization", "Bearer jeton"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    @DisplayName("Le client annule sa commande encore en attente")
    void clientAnnule() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(orderService.cancelByClient(sessionId, orderId)).thenReturn(order(orderId, OrderStatus.CANCELLED));

        mockMvc.perform(post("/api/client/orders/{id}/cancel", orderId).header("Authorization", "Bearer jeton"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        verify(orderService).cancelByClient(sessionId, orderId);
    }

    @Test
    @DisplayName("Une commande déjà en cuisine ne peut plus être annulée par le client (409)")
    void clientAnnulationRefusee() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(orderService.cancelByClient(sessionId, orderId))
                .thenThrow(new ApiException(ErrorCode.INVALID_ORDER_TRANSITION, "Cette commande ne peut plus être annulée."));

        mockMvc.perform(post("/api/client/orders/{id}/cancel", orderId).header("Authorization", "Bearer jeton"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_ORDER_TRANSITION"));
    }

    @Test
    @DisplayName("L'annulation sans jeton de session reçoit 401")
    void clientAnnulationSansJeton() throws Exception {
        mockMvc.perform(post("/api/client/orders/{id}/cancel", UUID.randomUUID()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        verifyNoInteractions(orderService);
    }

    @Test
    @DisplayName("Le personnel liste les commandes selon son rôle")
    void staffListe() throws Exception {
        when(orderService.listOrders(null, Role.SERVER)).thenReturn(List.of(order(UUID.randomUUID())));

        mockMvc.perform(get("/api/staff/orders").header("X-Staff-Role", "SERVER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists());

        verify(orderService).listOrders(null, Role.SERVER);
    }

    @Test
    @DisplayName("Le personnel peut filtrer par statut")
    void staffFiltreStatut() throws Exception {
        when(orderService.listOrders(OrderStatus.PREPARING, Role.COOK)).thenReturn(List.of());

        mockMvc.perform(get("/api/staff/orders")
                        .header("X-Staff-Role", "COOK")
                        .param("status", "PREPARING"))
                .andExpect(status().isOk());

        verify(orderService).listOrders(OrderStatus.PREPARING, Role.COOK);
    }

    @Test
    @DisplayName("Un statut de filtre inconnu renvoie 400")
    void staffFiltreInvalide() throws Exception {
        mockMvc.perform(get("/api/staff/orders")
                        .header("X-Staff-Role", "SERVER")
                        .param("status", "TERMINE"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Le personnel sans rôle reçoit 401")
    void staffSansRole() throws Exception {
        mockMvc.perform(get("/api/staff/orders"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("L'admin n'utilise pas les routes de commandes (403)")
    void adminRefuse() throws Exception {
        mockMvc.perform(get("/api/staff/orders").header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Le détail d'une commande est accessible au serveur")
    void staffDetail() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(orderService.getOrder(orderId, Role.SERVER)).thenReturn(order(orderId));

        mockMvc.perform(get("/api/staff/orders/{id}", orderId).header("X-Staff-Role", "SERVER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId.toString()));
    }

    @Test
    @DisplayName("La présence d'un client à la table est vérifiée")
    void presence() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(orderService.verifyPresence(orderId)).thenReturn(true);

        mockMvc.perform(get("/api/staff/orders/{id}/presence", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(true));
    }

    @Test
    @DisplayName("Un serveur modifie une commande")
    void serveurModifie() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(orderService.modifyOrder(eq(orderId), any(ModifyOrderRequest.class))).thenReturn(order(orderId));

        mockMvc.perform(put("/api/staff/orders/{id}", orderId)
                        .header("X-Staff-Role", "SERVER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"dishId\":\"" + UUID.randomUUID() + "\",\"quantity\":1}]}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Un cuisinier ne peut pas modifier une commande (403)")
    void cuisinierNeModifiePas() throws Exception {
        mockMvc.perform(put("/api/staff/orders/{id}", UUID.randomUUID())
                        .header("X-Staff-Role", "COOK")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"dishId\":\"" + UUID.randomUUID() + "\",\"quantity\":1}]}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(orderService);
    }

    @Test
    @DisplayName("Un cuisinier annule une ligne avec un motif")
    void cuisinierAnnuleLigne() throws Exception {
        UUID orderId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        when(orderService.cancelItem(eq(orderId), eq(itemId), any(CancelItemRequest.class)))
                .thenReturn(order(orderId));

        mockMvc.perform(patch("/api/staff/orders/{id}/items/{itemId}/cancel", orderId, itemId)
                        .header("X-Staff-Role", "COOK")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Rupture de stock\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Un serveur ne peut pas annuler une ligne (403)")
    void serveurNAnnulePasLigne() throws Exception {
        mockMvc.perform(patch("/api/staff/orders/{id}/items/{itemId}/cancel", UUID.randomUUID(), UUID.randomUUID())
                        .header("X-Staff-Role", "SERVER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Rupture\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("L'annulation d'une ligne sans motif est refusée (400)")
    void annulationSansMotif() throws Exception {
        mockMvc.perform(patch("/api/staff/orders/{id}/items/{itemId}/cancel", UUID.randomUUID(), UUID.randomUUID())
                        .header("X-Staff-Role", "COOK")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    private static OrderResponse order(UUID orderId) {
        return order(orderId, OrderStatus.PENDING);
    }

    private static OrderResponse order(UUID orderId, OrderStatus status) {
        return new OrderResponse(orderId, UUID.randomUUID(), 4, UUID.randomUUID(), status,
                null, List.of(new OrderItemResponse(UUID.randomUUID(), UUID.randomUUID(), List.of(), List.of(), 1,
                        new BigDecimal("5000"), null, false, null)),
                null, null, new BigDecimal("5000"), Instant.now(), Instant.now());
    }
}

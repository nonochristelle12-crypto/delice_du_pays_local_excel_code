package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.lesdelicesdupays.backend.dto.request.CreateOrderRequest;
import com.lesdelicesdupays.backend.dto.response.ClientSessionResponse;
import com.lesdelicesdupays.backend.dto.response.OrderItemResponse;
import com.lesdelicesdupays.backend.dto.response.OrderResponse;
import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.service.interfaces.ClientSessionService;
import com.lesdelicesdupays.backend.service.interfaces.OrderService;

/**
 * Tests HTTP du passage de commande côté client : jeton de session obligatoire, corps validé, 201.
 */
class ClientOrderControllerTest {

    private ClientSessionService clientSessionService;
    private OrderService orderService;
    private MockMvc mockMvc;
    private UUID sessionId;

    @BeforeEach
    void setUp() {
        clientSessionService = mock(ClientSessionService.class);
        orderService = mock(OrderService.class);
        sessionId = UUID.randomUUID();
        when(clientSessionService.authenticate("jeton")).thenReturn(new ClientSessionResponse(
                sessionId, UUID.randomUUID(), SessionStatus.ACTIVE, Instant.now(), Instant.now()));
        mockMvc = MockMvcBuilders.standaloneSetup(new ClientOrderController(clientSessionService, orderService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /api/client/orders renvoie 201 avec la commande créée")
    void commandeCreee() throws Exception {
        UUID orderId = UUID.randomUUID();
        UUID dishId = UUID.randomUUID();
        when(orderService.placeOrder(eq(sessionId), any(CreateOrderRequest.class)))
                .thenReturn(order(orderId, dishId));

        mockMvc.perform(post("/api/client/orders")
                        .header("Authorization", "Bearer jeton")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"dishId\":\"" + dishId + "\",\"quantity\":2}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(orderId.toString()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    @Test
    @DisplayName("Sans jeton de session, la commande est refusée (401)")
    void commandeSansJeton() throws Exception {
        mockMvc.perform(post("/api/client/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"dishId\":\"" + UUID.randomUUID() + "\",\"quantity\":1}]}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderService);
    }

    @Test
    @DisplayName("Une commande vide est refusée (400)")
    void commandeVideRefusee() throws Exception {
        mockMvc.perform(post("/api/client/orders")
                        .header("Authorization", "Bearer jeton")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(orderService);
    }

    @Test
    @DisplayName("Une quantité nulle est refusée (400)")
    void quantiteInvalide() throws Exception {
        mockMvc.perform(post("/api/client/orders")
                        .header("Authorization", "Bearer jeton")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"dishId\":\"" + UUID.randomUUID() + "\",\"quantity\":0}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Le jeton est bien transmis au service d'authentification")
    void jetonTransmis() throws Exception {
        when(orderService.placeOrder(eq(sessionId), any(CreateOrderRequest.class)))
                .thenReturn(order(UUID.randomUUID(), UUID.randomUUID()));

        mockMvc.perform(post("/api/client/orders")
                        .header("Authorization", "Bearer jeton")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"dishId\":\"" + UUID.randomUUID() + "\",\"quantity\":1}]}"))
                .andExpect(status().isCreated());

        verify(clientSessionService).authenticate("jeton");
    }

    private static OrderResponse order(UUID orderId, UUID dishId) {
        return new OrderResponse(orderId, UUID.randomUUID(), 4, UUID.randomUUID(), OrderStatus.PENDING,
                null, List.of(new OrderItemResponse(UUID.randomUUID(), dishId, List.of(), List.of(), 2,
                        new BigDecimal("5000"), null, false, null)),
                null, null, new BigDecimal("10000"), Instant.now(), Instant.now());
    }
}

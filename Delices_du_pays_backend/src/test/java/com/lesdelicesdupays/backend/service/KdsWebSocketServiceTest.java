package com.lesdelicesdupays.backend.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.service.KdsWebSocketService;

/**
 * Tests unitaires de la diffusion STOMP vers l'écran cuisine (KDS).
 */
class KdsWebSocketServiceTest {

    private static final String COOK_TOPIC = "/topic/kds/orders/cook";
    private static final String SERVER_TOPIC = "/topic/kds/orders/server";

    private SimpMessagingTemplate messagingTemplate;
    private KdsWebSocketService service;

    @BeforeEach
    void setUp() {
        messagingTemplate = mock(SimpMessagingTemplate.class);
        service = new KdsWebSocketService(messagingTemplate);
    }

    @Test
    @DisplayName("Une commande envoyée en cuisine est diffusée au cuisinier et au serveur")
    void sentToKitchenDiffuseAuxDeuxRoles() {
        service.notifyOrderStatusChanged(UUID.randomUUID(), OrderStatus.SENT_TO_KITCHEN, Role.SERVER);

        verify(messagingTemplate).convertAndSend(eq(COOK_TOPIC), any(Object.class));
        verify(messagingTemplate).convertAndSend(eq(SERVER_TOPIC), any(Object.class));
    }

    @Test
    @DisplayName("Une commande en préparation est diffusée au cuisinier et au serveur")
    void preparingDiffuseAuxDeuxRoles() {
        service.notifyOrderStatusChanged(UUID.randomUUID(), OrderStatus.PREPARING, Role.COOK);

        verify(messagingTemplate).convertAndSend(eq(COOK_TOPIC), any(Object.class));
        verify(messagingTemplate).convertAndSend(eq(SERVER_TOPIC), any(Object.class));
    }

    @Test
    @DisplayName("Une commande en attente n'est pas diffusée au cuisinier")
    void pendingNonDiffuseAuCuisinier() {
        service.notifyOrderStatusChanged(UUID.randomUUID(), OrderStatus.PENDING, Role.SERVER);

        verify(messagingTemplate, never()).convertAndSend(eq(COOK_TOPIC), any(Object.class));
        verify(messagingTemplate).convertAndSend(eq(SERVER_TOPIC), any(Object.class));
    }

    @Test
    @DisplayName("Une commande rejetée n'est pas diffusée au cuisinier")
    void rejectedNonDiffuseAuCuisinier() {
        service.notifyOrderStatusChanged(UUID.randomUUID(), OrderStatus.REJECTED, Role.SERVER);

        verify(messagingTemplate, never()).convertAndSend(eq(COOK_TOPIC), any(Object.class));
        verify(messagingTemplate).convertAndSend(eq(SERVER_TOPIC), any(Object.class));
    }
}

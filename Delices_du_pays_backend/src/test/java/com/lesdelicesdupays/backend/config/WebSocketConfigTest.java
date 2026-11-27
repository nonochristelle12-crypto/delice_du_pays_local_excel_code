package com.lesdelicesdupays.backend.config;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;

import com.lesdelicesdupays.backend.security.StompAuthChannelInterceptor;

/**
 * Vérifie que le broker simple couvre toutes les destinations utilisées par l'application
 * et que l'intercepteur d'authentification STOMP est bien branché.
 */
class WebSocketConfigTest {

    private final StompAuthChannelInterceptor interceptor = mock(StompAuthChannelInterceptor.class);

    @Test
    @DisplayName("Le broker écoute /topic, préfixe commun du KDS, du staff et des clients")
    void leBrokerCouvreToutesLesDestinations() {
        MessageBrokerRegistry registry = mock(MessageBrokerRegistry.class);

        new WebSocketConfig("http://localhost:5173", interceptor).configureMessageBroker(registry);

        verify(registry).enableSimpleBroker("/topic");
        verify(registry).setApplicationDestinationPrefixes("/app");
    }

    @Test
    @DisplayName("Les destinations diffusées par les services sont sous le préfixe du broker")
    void destinationsDesServicesCouvertes() {
        String broker = WebSocketConfig.BROKER_PREFIX;

        assertTrue("/topic/kds/orders/cook".startsWith(broker));
        assertTrue(("/topic/staff/" + "id").startsWith(broker));
        assertTrue(("/topic/client/session/" + "id").startsWith(broker));
    }

    @Test
    @DisplayName("L'intercepteur d'authentification STOMP est enregistré sur le canal entrant")
    void intercepteurAuthEnregistre() {
        ChannelRegistration registration = mock(ChannelRegistration.class);

        new WebSocketConfig("http://localhost:5173", interceptor).configureClientInboundChannel(registration);

        verify(registration).interceptors(interceptor);
    }
}

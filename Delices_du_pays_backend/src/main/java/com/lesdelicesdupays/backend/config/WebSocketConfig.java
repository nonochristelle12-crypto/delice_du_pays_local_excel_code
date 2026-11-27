package com.lesdelicesdupays.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import com.lesdelicesdupays.backend.security.StompAuthChannelInterceptor;

/**
 * Configuration STOMP pour la diffusion temps réel vers le KDS, les tablettes serveurs et les PWA clients.
 * <p>
 * Endpoint WebSocket : {@code /kds} (avec SockJS pour la compatibilité navigateur).
 * Broker simple : {@code /topic} — il couvre à la fois :
 * <ul>
 *   <li>{@code /topic/kds/...} pour la file cuisine ;</li>
 *   <li>{@code /topic/staff/{userId}} pour les notifications d'un employé ;</li>
 *   <li>{@code /topic/client/session/{sessionId}} pour les notifications d'un client.</li>
 * </ul>
 * <p>
 * Préfixe d'application : {@code /app} — le backend envoie les messages via
 * {@code messagingTemplate.convertAndSend(...)}.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    /** Préfixe du broker simple : toutes les destinations d'abonnement commencent par /topic. */
    static final String BROKER_PREFIX = "/topic";

    private final String[] allowedOrigins;
    private final StompAuthChannelInterceptor stompAuthChannelInterceptor;

    public WebSocketConfig(
            @Value("${app.cors.allowed-origins:http://localhost:5173,http://localhost:3000}") String allowedOrigins,
            StompAuthChannelInterceptor stompAuthChannelInterceptor) {
        this.allowedOrigins = allowedOrigins.split("\\s*,\\s*");
        this.stompAuthChannelInterceptor = stompAuthChannelInterceptor;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/kds")
                .setAllowedOrigins(allowedOrigins)
                .withSockJS(); // fallback HTTP pour anciens navigateurs / proxys
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // /topic et pas /topic/kds : sinon les notifications /topic/staff/** et
        // /topic/client/session/** sont silencieusement ignorées par le broker.
        registry.enableSimpleBroker(BROKER_PREFIX);
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        // Authentifie CONNECT et vérifie chaque SUBSCRIBE (staff, client, KDS).
        registration.interceptors(stompAuthChannelInterceptor);
    }
}

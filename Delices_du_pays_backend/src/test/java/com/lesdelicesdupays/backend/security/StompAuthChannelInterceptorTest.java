package com.lesdelicesdupays.backend.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.support.MessageHeaderAccessor;

import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.model.ClientSession;
import com.lesdelicesdupays.backend.model.User;
import com.lesdelicesdupays.backend.repository.ClientSessionRepository;
import com.lesdelicesdupays.backend.repository.UserRepository;

/**
 * Tests de l'authentification et de l'autorisation des abonnements STOMP.
 */
class StompAuthChannelInterceptorTest {

    private JwtService jwtService;
    private UserRepository userRepository;
    private ClientSessionRepository sessionRepository;
    private StompAuthChannelInterceptor interceptor;

    @BeforeEach
    void setUp() {
        jwtService = mock(JwtService.class);
        userRepository = mock(UserRepository.class);
        sessionRepository = mock(ClientSessionRepository.class);
        interceptor = new StompAuthChannelInterceptor(true, jwtService, userRepository, sessionRepository);
    }

    @Test
    @DisplayName("En mode démonstration (sécurité désactivée), aucune authentification n'est exigée")
    void modeDemoLaissePasser() {
        StompAuthChannelInterceptor demo = new StompAuthChannelInterceptor(false, jwtService,
                userRepository, sessionRepository);

        Message<?> message = connect(null, new HashMap<>());

        assertDoesNotThrow(() -> demo.preSend(message, null));
    }

    @Test
    @DisplayName("Un CONNECT sans jeton est refusé")
    void connectSansJetonRefuse() {
        Message<?> message = connect(null, new HashMap<>());

        MessagingException ex = assertThrows(MessagingException.class, () -> interceptor.preSend(message, null));
        assertTrue(ex.getMessage().contains("Jeton manquant"));
    }

    @Test
    @DisplayName("Un jeton JWT valide mémorise l'identité et le rôle de l'employé")
    void connectStaffMemoriseIdentite() {
        UUID userId = UUID.randomUUID();
        User user = new User("cook@test.cm", "hash", "Cuisinier", Role.COOK);
        user.setId(userId);
        when(jwtService.extractUserId("jwt")).thenReturn(Optional.of(userId));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        Map<String, Object> attributes = new HashMap<>();

        Message<?> result = interceptor.preSend(connect("jwt", attributes), null);

        assertEquals(userId, attributes.get(StompAuthChannelInterceptor.ATTR_USER_ID));
        assertEquals(Role.COOK, attributes.get(StompAuthChannelInterceptor.ATTR_ROLE));
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(result, StompHeaderAccessor.class);
        assertNotNull(accessor.getUser());
    }

    @Test
    @DisplayName("Un jeton de session client mémorise la session, sans rôle employé")
    void connectClientMemoriseSession() {
        ClientSession session = new ClientSession(UUID.randomUUID(), "session-token");
        when(jwtService.extractUserId("session-token")).thenReturn(Optional.empty());
        when(sessionRepository.findByToken("session-token")).thenReturn(Optional.of(session));
        Map<String, Object> attributes = new HashMap<>();

        interceptor.preSend(connect("session-token", attributes), null);

        assertEquals(session.getId(), attributes.get(StompAuthChannelInterceptor.ATTR_SESSION_ID));
        assertNull(attributes.get(StompAuthChannelInterceptor.ATTR_ROLE));
    }

    @Test
    @DisplayName("Un jeton inconnu est refusé")
    void connectJetonInconnuRefuse() {
        when(jwtService.extractUserId("inconnu")).thenReturn(Optional.empty());
        when(sessionRepository.findByToken("inconnu")).thenReturn(Optional.empty());

        assertThrows(MessagingException.class,
                () -> interceptor.preSend(connect("inconnu", new HashMap<>()), null));
    }

    @Test
    @DisplayName("Un employé peut écouter ses propres notifications")
    void subscribeStaffPropreAutorise() {
        UUID userId = UUID.randomUUID();
        Map<String, Object> attributes = staffAttributes(userId, Role.SERVER);

        assertDoesNotThrow(() -> interceptor.preSend(
                subscribe("/topic/staff/" + userId, attributes), null));
    }

    @Test
    @DisplayName("Un employé ne peut pas écouter les notifications d'un autre")
    void subscribeStaffAutruiRefuse() {
        Map<String, Object> attributes = staffAttributes(UUID.randomUUID(), Role.SERVER);

        assertThrows(MessagingException.class, () -> interceptor.preSend(
                subscribe("/topic/staff/" + UUID.randomUUID(), attributes), null));
    }

    @Test
    @DisplayName("Un client peut écouter sa session mais pas celle d'un autre")
    void subscribeClientLimiteASaSession() {
        UUID sessionId = UUID.randomUUID();
        Map<String, Object> attributes = new HashMap<>();
        attributes.put(StompAuthChannelInterceptor.ATTR_SESSION_ID, sessionId);

        assertDoesNotThrow(() -> interceptor.preSend(
                subscribe("/topic/client/session/" + sessionId, attributes), null));
        assertThrows(MessagingException.class, () -> interceptor.preSend(
                subscribe("/topic/client/session/" + UUID.randomUUID(), attributes), null));
    }

    @Test
    @DisplayName("Le KDS est réservé aux rôles COOK et SERVER")
    void subscribeKdsReserveAuPersonnel() {
        assertDoesNotThrow(() -> interceptor.preSend(
                subscribe("/topic/kds/orders/cook", staffAttributes(UUID.randomUUID(), Role.COOK)), null));

        Map<String, Object> client = new HashMap<>();
        client.put(StompAuthChannelInterceptor.ATTR_SESSION_ID, UUID.randomUUID());
        assertThrows(MessagingException.class,
                () -> interceptor.preSend(subscribe("/topic/kds/orders/cook", client), null));
    }

    @Test
    @DisplayName("Une destination inconnue est refusée")
    void subscribeDestinationInconnueRefusee() {
        assertThrows(MessagingException.class, () -> interceptor.preSend(
                subscribe("/topic/autre", staffAttributes(UUID.randomUUID(), Role.SERVER)), null));
    }

    @Test
    @DisplayName("Un client ne peut pas écouter les notifications du personnel")
    void subscribeStaffRefuseAuClient() {
        Map<String, Object> client = new HashMap<>();
        client.put(StompAuthChannelInterceptor.ATTR_SESSION_ID, UUID.randomUUID());

        assertThrows(MessagingException.class, () -> interceptor.preSend(
                subscribe("/topic/staff/" + UUID.randomUUID(), client), null));
    }

    @Test
    @DisplayName("Un employé ne peut pas écouter la session d'un client")
    void subscribeClientRefuseAuStaff() {
        assertThrows(MessagingException.class, () -> interceptor.preSend(
                subscribe("/topic/client/session/" + UUID.randomUUID(),
                        staffAttributes(UUID.randomUUID(), Role.SERVER)), null));
    }

    // ---------- Outils ----------

    private static Map<String, Object> staffAttributes(UUID userId, Role role) {
        Map<String, Object> attributes = new HashMap<>();
        attributes.put(StompAuthChannelInterceptor.ATTR_USER_ID, userId);
        attributes.put(StompAuthChannelInterceptor.ATTR_ROLE, role);
        return attributes;
    }

    private static Message<?> connect(String token, Map<String, Object> attributes) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setSessionAttributes(attributes);
        if (token != null) {
            accessor.setNativeHeader("Authorization", "Bearer " + token);
        }
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private static Message<?> subscribe(String destination, Map<String, Object> attributes) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination(destination);
        accessor.setSessionAttributes(attributes);
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}

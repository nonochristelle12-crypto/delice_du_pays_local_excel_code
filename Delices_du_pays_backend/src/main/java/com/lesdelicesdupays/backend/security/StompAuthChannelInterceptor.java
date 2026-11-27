package com.lesdelicesdupays.backend.security;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.model.ClientSession;
import com.lesdelicesdupays.backend.model.User;
import com.lesdelicesdupays.backend.repository.ClientSessionRepository;
import com.lesdelicesdupays.backend.repository.UserRepository;

/**
 * Authentifie et autorise les connexions STOMP quand la sécurité est active.
 * <p>
 * Le client envoie sur la trame {@code CONNECT} un en-tête natif
 * {@code Authorization: Bearer <jeton>} :
 * <ul>
 *   <li>jeton JWT du personnel → accès aux destinations de son compte et au KDS selon son rôle ;</li>
 *   <li>jeton de session client → accès uniquement à {@code /topic/client/session/{saSession}}.</li>
 * </ul>
 * <p>
 * Sans cet intercepteur, n'importe qui connaissant un identifiant pouvait écouter les notifications
 * d'un autre employé ou d'une autre table.
 * <p>
 * Quand {@code app.security.enabled=false} (mode démonstration), les règles sont désactivées comme
 * pour le reste de l'API : le but est de garder un environnement de démo utilisable sans authentification.
 */
@Component
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    static final String ATTR_USER_ID = "stomp.userId";
    static final String ATTR_ROLE = "stomp.role";
    static final String ATTR_SESSION_ID = "stomp.sessionId";

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String KDS_TOPIC = "/topic/kds";
    private static final String STAFF_TOPIC = "/topic/staff/";
    private static final String CLIENT_TOPIC = "/topic/client/session/";

    private final boolean securityEnabled;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final ClientSessionRepository sessionRepository;

    public StompAuthChannelInterceptor(@Value("${app.security.enabled:false}") boolean securityEnabled,
                                       JwtService jwtService,
                                       UserRepository userRepository,
                                       ClientSessionRepository sessionRepository) {
        this.securityEnabled = securityEnabled;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || !securityEnabled) {
            return message; // mode démonstration ou trame non STOMP
        }
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticate(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            authorizeSubscription(accessor);
        }
        return message;
    }

    /** Lit le jeton de la trame CONNECT et mémorise l'identité dans la session WebSocket. */
    private void authenticate(StompHeaderAccessor accessor) {
        String token = extractBearerToken(accessor.getFirstNativeHeader("Authorization"));
        if (token == null) {
            throw denied("Jeton manquant : envoyez Authorization: Bearer <jeton> sur CONNECT.");
        }
        Map<String, Object> attributes = accessor.getSessionAttributes();
        if (attributes == null) {
            throw denied("Session WebSocket sans attributs : connexion refusée.");
        }

        Optional<UUID> staffId = jwtService.extractUserId(token);
        if (staffId.isPresent()) {
            User user = userRepository.findById(staffId.get())
                    .filter(User::isActive)
                    .orElseThrow(() -> denied("Compte inactif ou inconnu."));
            attributes.put(ATTR_USER_ID, user.getId());
            attributes.put(ATTR_ROLE, user.getRole());
            accessor.setUser(new UsernamePasswordAuthenticationToken(user.getId().toString(), null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))));
            return;
        }

        ClientSession session = sessionRepository.findByToken(token)
                .filter(s -> s.getStatus() == SessionStatus.ACTIVE)
                .orElseThrow(() -> denied("Jeton de session invalide ou expiré."));
        attributes.put(ATTR_SESSION_ID, session.getId());
    }

    /** Vérifie que la destination demandée appartient bien à l'identité authentifiée. */
    private void authorizeSubscription(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null) {
            return; // certaines trames techniques n'ont pas de destination
        }
        Map<String, Object> attributes = accessor.getSessionAttributes();
        if (attributes == null) {
            throw denied("Session WebSocket sans attributs.");
        }

        if (destination.equals(KDS_TOPIC) || destination.startsWith(KDS_TOPIC + "/")) {
            Role role = (Role) attributes.get(ATTR_ROLE);
            if (role != Role.COOK && role != Role.SERVER) {
                throw denied("Le KDS est réservé aux rôles COOK et SERVER.");
            }
            return;
        }
        if (destination.startsWith(STAFF_TOPIC)) {
            UUID userId = (UUID) attributes.get(ATTR_USER_ID);
            if (userId == null || !destination.equals(STAFF_TOPIC + userId)) {
                throw denied("Vous ne pouvez écouter que vos propres notifications.");
            }
            return;
        }
        if (destination.startsWith(CLIENT_TOPIC)) {
            UUID sessionId = (UUID) attributes.get(ATTR_SESSION_ID);
            if (sessionId == null || !destination.equals(CLIENT_TOPIC + sessionId)) {
                throw denied("Vous ne pouvez écouter que la session qui vous a ouvert le jeton.");
            }
            return;
        }
        throw denied("Destination non autorisée : " + destination);
    }

    private static String extractBearerToken(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return null;
        }
        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }

    private static MessagingException denied(String message) {
        return new MessagingException(message);
    }
}

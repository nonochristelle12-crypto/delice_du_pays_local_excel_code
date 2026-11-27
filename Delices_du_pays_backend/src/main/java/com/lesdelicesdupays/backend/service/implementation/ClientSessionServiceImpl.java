package com.lesdelicesdupays.backend.service.implementation;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.lesdelicesdupays.backend.dto.request.OpenSessionRequest;
import com.lesdelicesdupays.backend.dto.response.ClientSessionResponse;
import com.lesdelicesdupays.backend.dto.response.OpenSessionResponse;
import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.BusinessRuleException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.ResourceNotFoundException;
import com.lesdelicesdupays.backend.mapper.ClientSessionMapper;
import com.lesdelicesdupays.backend.model.ClientSession;
import com.lesdelicesdupays.backend.model.RestaurantTable;
import com.lesdelicesdupays.backend.repository.ClientSessionRepository;
import com.lesdelicesdupays.backend.repository.RestaurantTableRepository;
import com.lesdelicesdupays.backend.service.interfaces.ClientSessionService;

/**
 * Sessions client : ouverture, authentification par jeton, fermeture.
 */
@Service
public class ClientSessionServiceImpl implements ClientSessionService {

    private static final SecureRandom RANDOM = new SecureRandom(); // générateur aléatoire cryptographique

    private final ClientSessionRepository sessionRepository;
    private final RestaurantTableRepository tableRepository;
    private final long inactivityMinutes;

    public ClientSessionServiceImpl(ClientSessionRepository sessionRepository,
                                    RestaurantTableRepository tableRepository,
                                    @Value("${app.session.inactivity-minutes:60}") long inactivityMinutes) {
        this.sessionRepository = sessionRepository;
        this.tableRepository = tableRepository;
        this.inactivityMinutes = inactivityMinutes;
    }

    @Override
    public OpenSessionResponse openSession(OpenSessionRequest request) {
        RestaurantTable table = tableRepository.findByNumber(request.tableNumber())
                .orElseThrow(() -> new ResourceNotFoundException("Table", request.tableNumber()));
        if (!table.isActive()) {
            throw new BusinessRuleException(ErrorCode.TABLE_INACTIVE, "Cette table n'est pas disponible.");
        }
        ClientSession session = new ClientSession(table.getId(), generateToken());
        return ClientSessionMapper.toOpenResponse(sessionRepository.save(session)); // seul endroit où le jeton est renvoyé
    }

    @Override
    public ClientSessionResponse authenticate(String token) {
        if (token == null || token.isBlank()) {
            throw invalidSession();
        }
        ClientSession session = sessionRepository.findByToken(token)
                .orElseThrow(ClientSessionServiceImpl::invalidSession);
        if (session.getStatus() != SessionStatus.ACTIVE) {
            throw invalidSession(); // même message pour une session fermée ou expirée
        }
        session.setLastActivityAt(Instant.now()); // repousse l'expiration d'1 h
        return ClientSessionMapper.toResponse(sessionRepository.save(session));
    }

    @Override
    public List<ClientSessionResponse> listActiveSessions(UUID tableId) {
        List<ClientSession> sessions = (tableId == null)
                ? sessionRepository.findByStatusOrderByOpenedAtAsc(SessionStatus.ACTIVE)
                : sessionRepository.findByTableIdAndStatus(tableId, SessionStatus.ACTIVE);
        return ClientSessionMapper.toResponseList(sessions);
    }

    @Override
    public ClientSessionResponse validatePayment(UUID sessionId) {
        return close(sessionId); // le paiement a lieu hors application : on ferme seulement la session
    }

    @Override
    public ClientSessionResponse resetSession(UUID sessionId) {
        return close(sessionId); // même effet, à l'initiative du serveur ; l'historique des commandes reste
    }

    @Override
    public int closeInactiveSessions() {
        Instant limit = Instant.now().minus(inactivityMinutes, ChronoUnit.MINUTES);
        List<ClientSession> inactive = sessionRepository.findByStatusAndLastActivityAtBefore(SessionStatus.ACTIVE, limit);
        inactive.forEach(session -> session.setStatus(SessionStatus.CLOSED));
        sessionRepository.saveAll(inactive);
        return inactive.size();
    }

    private ClientSessionResponse close(UUID sessionId) {
        ClientSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session", sessionId));
        if (session.getStatus() == SessionStatus.CLOSED) {
            throw new BusinessRuleException(ErrorCode.BUSINESS_RULE_VIOLATION, "Cette session est déjà fermée.");
        }
        session.setStatus(SessionStatus.CLOSED);
        return ClientSessionMapper.toResponse(sessionRepository.save(session));
    }

    // Jeton de 32 octets aléatoires, encodé en texte utilisable dans une URL ou un en-tête (43 caractères)
    private static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // Aucune indication sur la cause (jeton inconnu, session fermée, expirée...)
    private static ApiException invalidSession() {
        return new ApiException(ErrorCode.UNAUTHORIZED, "Session invalide ou expirée.");
    }
}
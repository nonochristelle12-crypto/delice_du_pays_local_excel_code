package com.lesdelicesdupays.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.lesdelicesdupays.backend.dto.response.ServerCallResponse;
import com.lesdelicesdupays.backend.enums.CallStatus;
import com.lesdelicesdupays.backend.enums.NotificationType;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.BusinessRuleException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.model.ClientSession;
import com.lesdelicesdupays.backend.model.RestaurantTable;
import com.lesdelicesdupays.backend.model.ServerCall;
import com.lesdelicesdupays.backend.repository.ClientSessionRepository;
import com.lesdelicesdupays.backend.repository.RestaurantTableRepository;
import com.lesdelicesdupays.backend.repository.ServerCallRepository;
import com.lesdelicesdupays.backend.service.implementation.ServerCallServiceImpl;
import com.lesdelicesdupays.backend.service.interfaces.NotificationService;

/**
 * Tests unitaires des appels serveur (bip), sans MongoDB.
 */
class ServerCallServiceImplTest {

    private ServerCallRepository callRepository;
    private ClientSessionRepository sessionRepository;
    private RestaurantTableRepository tableRepository;
    private NotificationService notificationService;
    private ServerCallServiceImpl service;

    private final UUID sessionId = UUID.randomUUID();
    private final UUID tableId = UUID.randomUUID();
    private final UUID serverId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        callRepository = mock(ServerCallRepository.class);
        sessionRepository = mock(ClientSessionRepository.class);
        tableRepository = mock(RestaurantTableRepository.class);
        notificationService = mock(NotificationService.class);
        service = new ServerCallServiceImpl(callRepository, sessionRepository, tableRepository, notificationService);

        when(tableRepository.findById(any()))
                .thenReturn(Optional.of(new RestaurantTable(3, true)));
    }

    @Test
    @DisplayName("Un client d'une session active peut appeler le serveur")
    void appelDepuisSessionActive() {
        ClientSession session = session(SessionStatus.ACTIVE);
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        when(callRepository.existsBySessionIdAndStatus(sessionId, CallStatus.PENDING)).thenReturn(false);
        when(callRepository.save(any(ServerCall.class))).thenAnswer(inv -> inv.getArgument(0));

        ServerCallResponse response = service.callServer(sessionId);

        assertNotNull(response);
        assertEquals(tableId, response.tableId());
        assertEquals(3, response.tableNumber());
        assertEquals(CallStatus.PENDING, response.status());
        verify(notificationService).notifyRoles(eq(java.util.List.of(Role.SERVER)),
                eq(NotificationType.CALL_RECEIVED), any());
    }

    @Test
    @DisplayName("Un deuxième appel en attente est refusé")
    void deuxiemeAppelRefuse() {
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session(SessionStatus.ACTIVE)));
        when(callRepository.existsBySessionIdAndStatus(sessionId, CallStatus.PENDING)).thenReturn(true);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> service.callServer(sessionId));
        assertEquals(ErrorCode.BUSINESS_RULE_VIOLATION, ex.getErrorCode());
        verify(callRepository, never()).save(any());
    }

    @Test
    @DisplayName("Une session fermée ne peut pas appeler le serveur")
    void sessionFermeeRefusee() {
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session(SessionStatus.CLOSED)));

        ApiException ex = assertThrows(ApiException.class, () -> service.callServer(sessionId));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    @DisplayName("Un serveur acquitte un appel en attente")
    void acquittementDUnAppel() {
        ServerCall call = new ServerCall(tableId, sessionId);
        call.setId(UUID.randomUUID());
        when(callRepository.findById(call.getId())).thenReturn(Optional.of(call));
        when(callRepository.save(any(ServerCall.class))).thenAnswer(inv -> inv.getArgument(0));

        ServerCallResponse response = service.acknowledge(call.getId(), serverId);

        assertEquals(CallStatus.ACKNOWLEDGED, response.status());
        assertEquals(serverId, response.acknowledgedBy());
        assertNotNull(response.acknowledgedAt());
        verify(notificationService).notifySession(eq(sessionId), eq(NotificationType.CALL_ACKNOWLEDGED), any());
    }

    @Test
    @DisplayName("Acquitter deux fois le même appel est refusé")
    void doubleAcquittementRefuse() {
        ServerCall call = new ServerCall(tableId, sessionId);
        call.setId(UUID.randomUUID());
        call.setStatus(CallStatus.ACKNOWLEDGED);
        when(callRepository.findById(call.getId())).thenReturn(Optional.of(call));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.acknowledge(call.getId(), serverId));
        assertEquals(ErrorCode.BUSINESS_RULE_VIOLATION, ex.getErrorCode());
    }

    @Test
    @DisplayName("La purge supprime les appels acquittés avant la date limite")
    void purgeDesAppelsAcquittes() {
        Instant limit = Instant.now();
        when(callRepository.deleteByStatusAndAcknowledgedAtBefore(CallStatus.ACKNOWLEDGED, limit)).thenReturn(3L);

        assertEquals(3, service.purgeAcknowledgedBefore(limit));
    }

    private ClientSession session(SessionStatus status) {
        ClientSession session = new ClientSession(tableId, "jeton-de-test");
        session.setId(sessionId);
        session.setStatus(status);
        return session;
    }
}

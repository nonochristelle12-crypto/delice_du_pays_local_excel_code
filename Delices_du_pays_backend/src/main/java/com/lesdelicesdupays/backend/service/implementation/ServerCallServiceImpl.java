package com.lesdelicesdupays.backend.service.implementation;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.lesdelicesdupays.backend.dto.response.ServerCallResponse;
import com.lesdelicesdupays.backend.enums.CallStatus;
import com.lesdelicesdupays.backend.enums.NotificationType;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.BusinessRuleException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.ResourceNotFoundException;
import com.lesdelicesdupays.backend.mapper.ServerCallMapper;
import com.lesdelicesdupays.backend.model.ClientSession;
import com.lesdelicesdupays.backend.model.RestaurantTable;
import com.lesdelicesdupays.backend.model.ServerCall;
import com.lesdelicesdupays.backend.repository.ClientSessionRepository;
import com.lesdelicesdupays.backend.repository.RestaurantTableRepository;
import com.lesdelicesdupays.backend.repository.ServerCallRepository;
import com.lesdelicesdupays.backend.service.interfaces.NotificationService;
import com.lesdelicesdupays.backend.service.interfaces.ServerCallService;

/**
 * Gestion des appels serveur (bip) envoyés par les clients depuis leur table.
 */
@Service
public class ServerCallServiceImpl implements ServerCallService {

    private static final Logger log = LoggerFactory.getLogger(ServerCallServiceImpl.class);

    private final ServerCallRepository callRepository;
    private final ClientSessionRepository sessionRepository;
    private final RestaurantTableRepository tableRepository;
    private final NotificationService notificationService;

    public ServerCallServiceImpl(ServerCallRepository callRepository,
                                 ClientSessionRepository sessionRepository,
                                 RestaurantTableRepository tableRepository,
                                 NotificationService notificationService) {
        this.callRepository = callRepository;
        this.sessionRepository = sessionRepository;
        this.tableRepository = tableRepository;
        this.notificationService = notificationService;
    }

    @Override
    public ServerCallResponse callServer(UUID sessionId) {
        ClientSession session = sessionRepository.findById(sessionId)
                .filter(s -> s.getStatus() == SessionStatus.ACTIVE)
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED, "Session invalide ou expirée."));

        if (callRepository.existsBySessionIdAndStatus(sessionId, CallStatus.PENDING)) {
            throw new BusinessRuleException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Le serveur a déjà été appelé : un appel est en attente.");
        }

        ServerCall call = new ServerCall(session.getTableId(), sessionId);
        ServerCall saved = callRepository.save(call);
        Integer tableNumber = numeroTable(session.getTableId());

        // Le serveur est notifié ; une notification ne doit jamais faire échouer l'appel
        try {
            String libelleTable = tableNumber != null ? "n°" + tableNumber : session.getTableId().toString();
            notificationService.notifyRoles(List.of(Role.SERVER), NotificationType.CALL_RECEIVED,
                    "Le client de la table " + libelleTable + " appelle le serveur.");
        } catch (RuntimeException e) {
            log.warn("Échec de la notification d'appel serveur", e);
        }
        return ServerCallMapper.toResponse(saved, tableNumber);
    }

    @Override
    public List<ServerCallResponse> listPendingCalls() {
        return callRepository.findByStatusOrderByCalledAtAsc(CallStatus.PENDING).stream()
                .map(call -> ServerCallMapper.toResponse(call, numeroTable(call.getTableId())))
                .toList();
    }

    @Override
    public ServerCallResponse acknowledge(UUID callId, UUID serverId) {
        ServerCall call = callRepository.findById(callId)
                .orElseThrow(() -> new ResourceNotFoundException("Appel serveur", callId));
        if (call.getStatus() == CallStatus.ACKNOWLEDGED) {
            throw new BusinessRuleException(ErrorCode.BUSINESS_RULE_VIOLATION, "Cet appel est déjà acquitté.");
        }
        call.setStatus(CallStatus.ACKNOWLEDGED);
        call.setAcknowledgedAt(Instant.now());
        call.setAcknowledgedBy(serverId);
        ServerCall saved = callRepository.save(call);

        // Le client est notifié que son appel a été pris en charge
        if (call.getSessionId() != null) {
            try {
                notificationService.notifySession(call.getSessionId(), NotificationType.CALL_ACKNOWLEDGED,
                        "Le serveur a pris en charge votre appel.");
            } catch (RuntimeException e) {
                log.warn("Échec de la notification d'acquittement", e);
            }
        }
        return ServerCallMapper.toResponse(saved, numeroTable(call.getTableId()));
    }

    /** Numéro lisible d'une table, ou null si la table n'existe plus. */
    private Integer numeroTable(UUID tableId) {
        if (tableId == null) {
            return null;
        }
        return tableRepository.findById(tableId)
                .map(RestaurantTable::getNumber)
                .orElse(null);
    }

    @Override
    public int purgeAcknowledgedBefore(Instant limit) {
        if (limit == null) {
            throw new IllegalArgumentException("La date limite est obligatoire.");
        }
        return (int) callRepository.deleteByStatusAndAcknowledgedAtBefore(CallStatus.ACKNOWLEDGED, limit);
    }
}
package com.lesdelicesdupays.backend.service.interfaces;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.lesdelicesdupays.backend.dto.response.ServerCallResponse;

/**
 * Contrat des appels du serveur (bip).
 */
public interface ServerCallService {

    /**
     * Le client appelle le serveur depuis sa table et le serveur est notifié (CALL_RECEIVED).
     * Erreur : BUSINESS_RULE_VIOLATION si cette session a déjà un appel en attente (anti-répétition).
     * @param sessionId session du client (issue du jeton)
     */
    ServerCallResponse callServer(UUID sessionId);

    /**
     * Appels en attente, le plus ancien d'abord.
     */
    List<ServerCallResponse> listPendingCalls();

    /**
     * Un serveur prend l'appel en charge et le client est notifié (CALL_ACKNOWLEDGED).
     * Erreurs : RESOURCE_NOT_FOUND, BUSINESS_RULE_VIOLATION si l'appel est déjà acquitté.
     * @param serverId serveur qui acquitte (issu du jeton)
     */
    ServerCallResponse acknowledge(UUID callId, UUID serverId);

    /**
     * Purge les appels acquittés avant la date limite (rétention, tâche planifiée).
     * @return nombre d'appels supprimés
     */
    int purgeAcknowledgedBefore(Instant limit);
}
package com.lesdelicesdupays.backend.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.lesdelicesdupays.backend.enums.CallStatus;
import com.lesdelicesdupays.backend.model.ServerCall;

/**
 * Repository Spring Data MongoDB pour l'entité ServerCall (collection "server_calls").
 */
public interface ServerCallRepository extends MongoRepository<ServerCall, UUID> {

    // Écran du serveur : les appels d'un état donné (ex : PENDING), le plus ancien d'abord
    List<ServerCall> findByStatusOrderByCalledAtAsc(CallStatus status);

    // Anti-doublon : vrai si cette session a déjà un appel dans cet état (un client ne peut pas empiler les bips en attente)
    boolean existsBySessionIdAndStatus(UUID sessionId, CallStatus status);

    // Liste de tous les appels (pour la purge avant date limite)
    List<ServerCall> findByStatus(CallStatus status);

    // Nombre d'appels acquittés dont l'heure d'acquittement est antérieure à la date limite
    long deleteByStatusAndAcknowledgedAtBefore(CallStatus status, Instant acknowledgedAt);
}
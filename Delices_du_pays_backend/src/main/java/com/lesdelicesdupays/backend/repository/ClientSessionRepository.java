package com.lesdelicesdupays.backend.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.model.ClientSession;

/**
 * Repository Spring Data MongoDB pour l'entité ClientSession (collection "client_sessions").
 */
public interface ClientSessionRepository extends MongoRepository<ClientSession, UUID> {

    // Authentification du client : retrouve sa session à partir du jeton reçu dans la requête (0 ou 1 résultat, le jeton est unique)
    Optional<ClientSession> findByToken(String token);

    // Sessions d'une table dans un état donné (ex : les sessions ACTIVE d'une table, pour la réinitialiser)
    List<ClientSession> findByTableIdAndStatus(UUID tableId, SessionStatus status);

    // Écran du serveur "clients connectés" : toutes les sessions d'un état donné, les plus anciennes d'abord (le tri par table se fait dans le service)
    List<ClientSession> findByStatusOrderByOpenedAtAsc(SessionStatus status);

    // Expiration : sessions d'un état donné dont la dernière activité est antérieure à la date limite (now moins 1 h)
    List<ClientSession> findByStatusAndLastActivityAtBefore(SessionStatus status, Instant limit);

    // Vrai si au moins une session a été ouverte sur cette table
    boolean existsByTableId(UUID tableId);
}
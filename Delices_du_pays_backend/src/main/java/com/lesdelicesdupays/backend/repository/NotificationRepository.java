package com.lesdelicesdupays.backend.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.time.Instant;
import com.lesdelicesdupays.backend.model.Notification;

/**
 * Repository Spring Data MongoDB pour l'entité Notification (collection "notifications").
 */
public interface NotificationRepository extends MongoRepository<Notification, UUID> {

    // Notifications d'un employé, la plus récente d'abord ; la taille de page borne le résultat
    List<Notification> findByRecipientUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    // Notifications d'un employé créées après une date (repli REST : rattrapage après une coupure WebSocket)
    List<Notification> findByRecipientUserIdAndCreatedAtAfterOrderByCreatedAtDesc(UUID userId, Instant since,
                                                                                  Pageable pageable);

    // Notifications d'un client (identifié par sa session), la plus récente d'abord
    List<Notification> findByRecipientSessionIdOrderByCreatedAtDesc(UUID sessionId, Pageable pageable);

    // Notifications d'un client créées après une date (même usage de rattrapage)
    List<Notification> findByRecipientSessionIdAndCreatedAtAfterOrderByCreatedAtDesc(UUID sessionId, Instant since,
                                                                                    Pageable pageable);

    // Pastille de l'employé : nombre de notifications non lues
    long countByRecipientUserIdAndReadFalse(UUID userId);

    // Supprime les notifications déjà lues et créées avant la date limite ; renvoie le nombre supprimé
    long deleteByReadTrueAndCreatedAtBefore(Instant limit);
}

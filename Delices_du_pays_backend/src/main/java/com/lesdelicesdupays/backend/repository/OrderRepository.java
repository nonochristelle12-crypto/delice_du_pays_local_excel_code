package com.lesdelicesdupays.backend.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.mongodb.repository.Query;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.model.Order;

/**
 * Repository Spring Data MongoDB pour l'entité Order (collection "orders").
 * Les requêtes dérivées génèrent des requêtes MongoDB à partir du nom de la méthode.
 */
public interface OrderRepository extends MongoRepository<Order, UUID> {

    // File d'attente de la cuisine : toutes les commandes du statut donné, triées par createdAt croissant (premier arrivé, premier servi)
    List<Order> findByStatusOrderByCreatedAtAsc(OrderStatus status);

    // File du serveur : commandes du statut donné créées avant la date limite (now moins le délai d'arrivée), les plus anciennes d'abord
    List<Order> findByStatusAndCreatedAtBeforeOrderByCreatedAtAsc(OrderStatus status, Instant limit);

    // Suivi du client : toutes les commandes passées par une session, dans l'ordre de passage
    List<Order> findBySessionIdOrderByCreatedAtAsc(UUID sessionId);

    // Idempotence offline : retrouve la commande déjà créée pour ce couple (session, identifiant client)
    Optional<Order> findBySessionIdAndClientRequestId(UUID sessionId, String clientRequestId);

    // Statistiques : commandes créées de "from" (inclus) à "to" (exclu)
    // Requête explicite : la requête dérivée avec deux bornes sur le même champ génère un critère MongoDB invalide
    @Query("{ 'createdAt': { $gte: ?0, $lt: ?1 } }")
    List<Order> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);

    // Vrai si au moins une commande contient ce plat (décide entre suppression réelle et archivage)
    boolean existsByItemsDishId(UUID dishId);

    // Vrai si au moins une ligne de commande a choisi cette option
    @Query(value = "{ 'items.optionIds': ?0 }", exists = true)
    boolean existsByOptionId(UUID optionId);

    // Vrai si au moins une commande a été passée à cette table
    boolean existsByTableId(UUID tableId);

    // Commandes ayant l'un des statuts donnés, la plus ancienne d'abord (liste du cuisinier)
    List<Order> findByStatusInOrderByCreatedAtAsc(Collection<OrderStatus> statuses);
}

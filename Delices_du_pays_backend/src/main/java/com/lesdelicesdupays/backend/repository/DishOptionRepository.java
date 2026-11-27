package com.lesdelicesdupays.backend.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.lesdelicesdupays.backend.model.DishOption;

/**
 * Repository Spring Data MongoDB pour l'entité DishOption (collection "dish_options").
 */
public interface DishOptionRepository extends MongoRepository<DishOption, UUID> {

    // Menu client : les options publiées d'un plat
    List<DishOption> findByDishIdAndPublishedTrue(UUID dishId);

    // Gestion admin : toutes les options d'un plat, publiées ou non, sauf les archivées
    List<DishOption> findByDishIdAndDeletedFalse(UUID dishId);

    // Options publiées de plusieurs plats d'un coup (évite une requête par plat pour le menu client)
    List<DishOption> findByDishIdInAndPublishedTrue(Collection<UUID> dishIds);

    // Synchronisation hors-ligne : options modifiées depuis une date (y compris archivées, pour les tombstones)
    List<DishOption> findByUpdatedAtAfter(Instant since);
}
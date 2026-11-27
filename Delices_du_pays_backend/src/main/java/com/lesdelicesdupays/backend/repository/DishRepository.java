package com.lesdelicesdupays.backend.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.lesdelicesdupays.backend.model.Dish;

/**
 * Repository Spring Data MongoDB pour l'entité Dish (collection "dishes").
 * Les requêtes dérivées permettent des recherches typées à partir de la sélection du champ.
 */
public interface DishRepository extends MongoRepository<Dish, UUID> {

    // Trouver tous les plats publiés d'une catégorie donnée (recherche par categoryId, filtre par published = true)
    List<Dish> findByPublishedTrueAndCategoryId(UUID categoryId);

    // Menu complet visible par le client : tous les plats publiés en une seule requête
    List<Dish> findByPublishedTrue();

    // Suppression d'une catégorie : vrai si elle contient encore au moins un plat (publié ou non)
    boolean existsByCategoryId(UUID categoryId);

    // Suppression d'une catégorie : vrai si elle contient encore au moins un plat non archivé
    boolean existsByCategoryIdAndDeletedFalse(UUID categoryId);

    // Liste de gestion (admin, cuisinier) : tous les plats d'une catégorie, publiés ou non, sauf les archivés
    List<Dish> findByCategoryIdAndDeletedFalse(UUID categoryId);

    // Tous les plats non archivés (liste du personnel)
    List<Dish> findByDeletedFalse();

    // Synchronisation hors-ligne : plats modifiés depuis une date (y compris archivés, pour les tombstones)
    List<Dish> findByUpdatedAtAfter(Instant since);
}
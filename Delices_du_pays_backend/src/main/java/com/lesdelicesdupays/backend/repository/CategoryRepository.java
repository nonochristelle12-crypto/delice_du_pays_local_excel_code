package com.lesdelicesdupays.backend.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.lesdelicesdupays.backend.model.Category;

/**
 * Repository Spring Data MongoDB pour l'entité Category (collection "categories").
 * MongoRepository<Entity, UUID> : Spring génère l'implémentation, l'interface ne sert que les requêtes dérivées.
 */
public interface CategoryRepository extends MongoRepository<Category, java.util.UUID> {

    // findByPublishedTrue : ne retourne que les catégories avec published = true ; OrderByDisplayOrderAsc : tri par displayOrder croissant
    List<Category> findByPublishedTrueOrderByDisplayOrderAsc();

    // Synchronisation hors-ligne : catégories modifiées depuis une date
    List<Category> findByUpdatedAtAfter(Instant since);
}

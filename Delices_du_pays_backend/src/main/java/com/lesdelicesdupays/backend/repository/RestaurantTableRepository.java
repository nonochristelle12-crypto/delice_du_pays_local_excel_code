package com.lesdelicesdupays.backend.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.lesdelicesdupays.backend.model.RestaurantTable;

/**
 * Repository Spring Data MongoDB pour l'entité RestaurantTable (collection "restaurant_tables").
 * Trouve une table par son numéro unique.
 */
public interface RestaurantTableRepository extends MongoRepository<RestaurantTable, UUID> {

    // findByNumber : retourne la table correspondant au numéro de table (Optional : 0 ou 1 résultat)
    Optional<RestaurantTable> findByNumber(int number);

    // Création d'une table : vrai si ce numéro est déjà pris
    boolean existsByNumber(int number);
}
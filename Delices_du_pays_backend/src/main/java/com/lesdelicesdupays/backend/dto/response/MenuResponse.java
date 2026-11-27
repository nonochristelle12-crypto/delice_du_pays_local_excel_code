package com.lesdelicesdupays.backend.dto.response;

import java.util.List;

/**
 * DTO de réponse pour le menu complet visible par le client.
 */
public record MenuResponse(
        List<MenuCategory> categories   // Catégories publiées, dans l'ordre d'affichage
) {

    /** Une catégorie avec ses plats publiés. */
    public record MenuCategory(
            CategoryResponse category,  // La catégorie
            List<MenuDish> dishes       // Ses plats publiés
    ) {
    }

    /** Un plat avec ses options publiées. */
    public record MenuDish(
            DishResponse dish,                  // Le plat
            List<DishOptionResponse> options    // Ses options publiées
    ) {
    }
}
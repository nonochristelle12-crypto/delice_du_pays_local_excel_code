package com.lesdelicesdupays.backend.mapper;

import com.lesdelicesdupays.backend.dto.response.DishResponse;
import com.lesdelicesdupays.backend.model.Dish;

/**
 * Mapper statique pour convertir Dish (entité MongoDB) en DTO de réponse DishResponse.
 */
public final class DishMapper {

    private DishMapper() {
        // Classe utilitaire : pas d'instanciation
    }

    /**
     * Convertit une entité Dish en DTO de réponse DishResponse.
     * @param dish Entité source (peut être null)
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static DishResponse toResponse(Dish dish) {
        if (dish == null) {
            return null;
        }
        return new DishResponse(
            dish.getId(),
            dish.getName(),
            dish.getDescription(),
            dish.getPrice(),
            dish.getImageUrl(),
            dish.getAllergens(),
            dish.isAvailable(),
            dish.isPublished(),
            dish.getCategoryId(),
            dish.getUpdatedAt()
        );
    }

    /**
     * Convertit une liste d'entités Dish en liste de DTO DishResponse.
     * @param dishes Liste d'entités source
     * @return Liste de DTO de réponse (même ordre)
     */
    public static java.util.List<DishResponse> toResponseList(java.util.List<Dish> dishes) {
        if (dishes == null) {
            return java.util.Collections.emptyList();
        }
        return dishes.stream()
            .map(DishMapper::toResponse)
            .toList();
    }
}
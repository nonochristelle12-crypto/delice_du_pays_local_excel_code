package com.lesdelicesdupays.backend.mapper;

import com.lesdelicesdupays.backend.dto.response.CategoryResponse;
import com.lesdelicesdupays.backend.model.Category;

/**
 * Mapper statique pour convertir Category (entité MongoDB) en CategoryResponse (DTO API).
 * Ne contient aucune logique métier, uniquement la projection des champs.
 */
public final class CategoryMapper {

    private CategoryMapper() {
        // Classe utilitaire : pas d'instanciation
    }

    /**
     * Convertit une entité Category en DTO de réponse CategoryResponse.
     * @param category Entité source (peut être null)
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static CategoryResponse toResponse(Category category) {
        if (category == null) {
            return null;
        }
        return new CategoryResponse(
            category.getId(),
            category.getName(),
            category.getDisplayOrder(),
            category.isPublished(),
            category.getUpdatedAt()
        );
    }

    /**
     * Convertit une liste d'entités Category en liste de DTO CategoryResponse.
     * @param categories Liste d'entités source
     * @return Liste de DTO de réponse (même ordre)
     */
    public static java.util.List<CategoryResponse> toResponseList(java.util.List<Category> categories) {
        if (categories == null) {
            return java.util.Collections.emptyList();
        }
        return categories.stream()
            .map(CategoryMapper::toResponse)
            .toList();
    }
}
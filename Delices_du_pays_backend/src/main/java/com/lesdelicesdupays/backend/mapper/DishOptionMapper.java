package com.lesdelicesdupays.backend.mapper;

import java.util.Collections;
import java.util.List;

import com.lesdelicesdupays.backend.dto.response.DishOptionResponse;
import com.lesdelicesdupays.backend.model.DishOption;

/**
 * Mapper statique pour convertir DishOption (entité MongoDB) en DishOptionResponse (DTO API).
 */
public final class DishOptionMapper {

    private DishOptionMapper() {
        // Classe utilitaire : pas d'instanciation
    }

    /**
     * Convertit une DishOption en DishOptionResponse.
     * @param option Entité source (peut être null)
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static DishOptionResponse toResponse(DishOption option) {
        if (option == null) {
            return null;
        }
        return new DishOptionResponse(
                option.getId(),
                option.getDishId(),
                option.getName(),
                option.getExtraPrice(),
                option.isPublished(),
                option.getUpdatedAt()
        );
    }

    /**
     * Convertit une liste de DishOption en liste de DishOptionResponse.
     * @param options Liste d'entités source
     * @return Liste de DTO de réponse (même ordre)
     */
    public static List<DishOptionResponse> toResponseList(List<DishOption> options) {
        if (options == null) {
            return Collections.emptyList();
        }
        return options.stream()
                .map(DishOptionMapper::toResponse)
                .toList();
    }
}
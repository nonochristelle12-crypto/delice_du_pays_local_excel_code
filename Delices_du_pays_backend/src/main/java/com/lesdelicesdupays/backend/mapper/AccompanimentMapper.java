package com.lesdelicesdupays.backend.mapper;

import java.util.Collections;
import java.util.List;

import com.lesdelicesdupays.backend.dto.response.AccompanimentResponse;
import com.lesdelicesdupays.backend.model.Accompaniment;

/**
 * Mapper statique pour convertir Accompaniment (entité MongoDB) en AccompanimentResponse (DTO API).
 */
public final class AccompanimentMapper {

    private AccompanimentMapper() {
        // Classe utilitaire : pas d'instanciation
    }

    /**
     * Convertit un Accompaniment en AccompanimentResponse.
     * @param accompaniment Entité source (peut être null)
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static AccompanimentResponse toResponse(Accompaniment accompaniment) {
        if (accompaniment == null) {
            return null;
        }
        return new AccompanimentResponse(
                accompaniment.getId(),
                accompaniment.getName(),
                accompaniment.getExtraPrice(),
                accompaniment.isAvailable(),
                accompaniment.isPublished(),
                accompaniment.getUpdatedAt()
        );
    }

    /**
     * Convertit une liste d'Accompaniment en liste d'AccompanimentResponse.
     * @param accompaniments Liste d'entités source
     * @return Liste de DTO de réponse (même ordre)
     */
    public static List<AccompanimentResponse> toResponseList(List<Accompaniment> accompaniments) {
        if (accompaniments == null) {
            return Collections.emptyList();
        }
        return accompaniments.stream()
                .map(AccompanimentMapper::toResponse)
                .toList();
    }
}

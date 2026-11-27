package com.lesdelicesdupays.backend.mapper;

import com.lesdelicesdupays.backend.dto.response.RestaurantTableResponse;
import com.lesdelicesdupays.backend.model.RestaurantTable;

/**
 * Mapper statique pour convertir RestaurantTable (entité MongoDB) en RestaurantTableResponse (DTO API).
 */
public final class RestaurantTableMapper {

    private RestaurantTableMapper() {
        // Classe utilitaire : pas d'instanciation
    }

    /**
     * Convertit une entité RestaurantTable en DTO de réponse RestaurantTableResponse.
     * @param table Entité source (peut être null)
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static RestaurantTableResponse toResponse(RestaurantTable table) {
        if (table == null) {
            return null;
        }
        return new RestaurantTableResponse(
                table.getId(),
                table.getNumber(),
                table.getQrCodeUrl(),   // Adresse du QR code (nouveau champ)
                table.isActive(),
                table.getUpdatedAt()
        );
    }

    /**
     * Convertit une liste d'entités RestaurantTable en liste de DTO RestaurantTableResponse.
     * @param tables Liste d'entités source
     * @return Liste de DTO de réponse (même ordre)
     */
    public static java.util.List<RestaurantTableResponse> toResponseList(java.util.List<RestaurantTable> tables) {
        if (tables == null) {
            return java.util.Collections.emptyList();
        }
        return tables.stream()
            .map(RestaurantTableMapper::toResponse)
            .toList();
    }
}
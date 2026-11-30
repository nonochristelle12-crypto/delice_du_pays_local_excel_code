package com.lesdelicesdupays.backend.mapper;

import java.util.Collections;
import java.util.List;

import com.lesdelicesdupays.backend.dto.response.OrderItemResponse;
import com.lesdelicesdupays.backend.model.OrderItem;

/**
 * Mapper statique pour convertir OrderItem (classe imbriquée) en OrderItemResponse (DTO API).
 */
public final class OrderItemMapper {

    private OrderItemMapper() {
        // Classe utilitaire : pas d'instanciation
    }

    /**
     * Convertit un OrderItem en DTO de réponse OrderItemResponse.
     * @param item Objet source (peut être null)
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static OrderItemResponse toResponse(OrderItem item) {
        if (item == null) {
            return null;
        }
        return new OrderItemResponse(
                item.getId(),
                item.getDishId(),
                item.getOptionIds(),    // Anciennes options choisies (commandes historiques)
                item.getAccompanimentIds(), // Accompagnements partagés choisis
                item.getQuantity(),
                item.getUnitPrice(),
                item.getNotes(),
                item.isCancelled(),
                item.getCancellationReason()
        );
    }

    /**
     * Convertit une liste d'OrderItem en liste de DTO OrderItemResponse.
     * @param items Liste d'objets source
     * @return Liste de DTO de réponse (même ordre)
     */
    public static List<OrderItemResponse> toResponseList(List<OrderItem> items) {
        if (items == null) {
            return Collections.emptyList();
        }
        return items.stream()
            .map(OrderItemMapper::toResponse)
            .toList();
    }
}
package com.lesdelicesdupays.backend.mapper;

import java.util.Collections;
import java.util.List;

import com.lesdelicesdupays.backend.dto.response.OrderResponse;
import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.model.Order;

/**
 * Mapper statique pour convertir Order (entité MongoDB) en OrderResponse (DTO API).
 * Utilise OrderItemMapper pour les lignes de commande imbriquées.
 */
public final class OrderMapper {

    private OrderMapper() {
        // Classe utilitaire : pas d'instanciation
    }

    /**
     * Convertit une entité Order en DTO de réponse complet, destiné au personnel.
     * @param order Entité source (peut être null)
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static OrderResponse toResponse(Order order) {
        return toResponse(order, order == null ? 0 : order.getTableNumber());
    }

    /**
     * Variante avec numéro de table explicite : utilisée quand la commande a été créée
     * avant l'ajout du champ recopié (anciennes données sans tableNumber).
     * @param order Entité source (peut être null)
     * @param tableNumber Numéro de table à exposer
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static OrderResponse toResponse(Order order, int tableNumber) {
        if (order == null) {
            return null;
        }
        return new OrderResponse(
                order.getId(),
                order.getTableId(),
                tableNumber,
                order.getSessionId(),
                order.getStatus(),
                order.getNotes(),
                OrderItemMapper.toResponseList(order.getItems()),
                order.getRejectionReason(),
                order.getCancellationReason(),
                order.getTotal(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    /**
     * Convertit une entité Order en DTO de réponse destiné au client.
     * Le statut affiché est calculé par le service (le client ne voit jamais REJECTED) et le motif de rejet n'est pas exposé.
     * @param order Entité source (peut être null)
     * @param displayedStatus Statut à afficher au client, calculé par le service
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static OrderResponse toClientResponse(Order order, OrderStatus displayedStatus) {
        return toClientResponse(order, displayedStatus, order == null ? 0 : order.getTableNumber());
    }

    /**
     * Variante avec numéro de table explicite (voir {@link #toResponse(Order, int)}).
     * @param order Entité source (peut être null)
     * @param displayedStatus Statut à afficher au client, calculé par le service
     * @param tableNumber Numéro de table à exposer
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static OrderResponse toClientResponse(Order order, OrderStatus displayedStatus, int tableNumber) {
        if (order == null) {
            return null;
        }
        return new OrderResponse(
                order.getId(),
                order.getTableId(),
                tableNumber,
                order.getSessionId(),
                displayedStatus,                // Statut d'affichage fourni par le service
                order.getNotes(),
                OrderItemMapper.toResponseList(order.getItems()),
                null,                           // Motif de rejet masqué : le client ne voit jamais un rejet
                order.getCancellationReason(),
                order.getTotal(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    /**
     * Convertit une liste d'entités Order en liste de DTO OrderResponse (vue personnel).
     * @param orders Liste d'entités source
     * @return Liste de DTO de réponse (même ordre)
     */
    public static List<OrderResponse> toResponseList(List<Order> orders) {
        if (orders == null) {
            return Collections.emptyList();
        }
        return orders.stream()
                .map(OrderMapper::toResponse)
                .toList();
    }
}
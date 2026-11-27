package com.lesdelicesdupays.backend.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * DTO de réponse pour les statistiques de l'admin sur une période.
 */
public record StatisticsResponse(
        Instant from,                   // Début de la période (inclus)
        Instant to,                     // Fin de la période (exclue)
        long totalOrders,               // Nombre de commandes créées sur la période
        long completedOrders,           // Commandes terminées
        Long averagePreparationSeconds, // Temps moyen entre la création et le passage en COMPLETED, en secondes (null si aucune commande terminée)
        long cancelledOrders,           // Commandes annulées
        long rejectedOrders,            // Commandes au statut rejeté à cet instant
        BigDecimal revenue,             // Somme des totaux des commandes terminées, en XAF
        List<DishSales> topDishes       // Plats les plus vendus, du plus vendu au moins vendu
) {

    /** Ventes d'un plat sur la période. */
    public record DishSales(
            UUID dishId,                // Identifiant du plat
            String dishName,            // Nom du plat
            long quantity               // Quantité vendue (lignes non annulées des commandes terminées)
    ) {
    }
}
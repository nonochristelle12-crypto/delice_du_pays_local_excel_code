package com.lesdelicesdupays.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.lesdelicesdupays.backend.dto.response.StatisticsResponse;
import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.model.Dish;
import com.lesdelicesdupays.backend.model.Order;
import com.lesdelicesdupays.backend.model.OrderItem;
import com.lesdelicesdupays.backend.repository.DishRepository;
import com.lesdelicesdupays.backend.repository.OrderRepository;
import com.lesdelicesdupays.backend.service.implementation.StatisticsServiceImpl;

/**
 * Tests unitaires des statistiques : validation de période et calculs (sans MongoDB).
 */
class StatisticsServiceImplTest {

    private OrderRepository orderRepository;
    private DishRepository dishRepository;
    private StatisticsServiceImpl service;

    private final Instant from = Instant.parse("2026-11-01T00:00:00Z");
    private final Instant to = Instant.parse("2026-11-08T00:00:00Z");

    @BeforeEach
    void setUp() {
        orderRepository = mock(OrderRepository.class);
        dishRepository = mock(DishRepository.class);
        service = new StatisticsServiceImpl(orderRepository, dishRepository);
    }

    @Test
    @DisplayName("Une période inversée est refusée")
    void periodeInverseeRefusee() {
        ApiException ex = assertThrows(ApiException.class, () -> service.getStatistics(to, from));
        assertEquals(ErrorCode.VALIDATION_ERROR, ex.getErrorCode());
    }

    @Test
    @DisplayName("Une période de plus d'un an est refusée")
    void periodeTropLongueRefusee() {
        ApiException ex = assertThrows(ApiException.class,
                () -> service.getStatistics(from, from.plusSeconds(367L * 24 * 3600)));
        assertEquals(ErrorCode.VALIDATION_ERROR, ex.getErrorCode());
    }

    @Test
    @DisplayName("Chiffre d'affaires et plats vendus calculés sur les commandes terminées uniquement")
    void calculDuChiffreDAffairesEtDesPlats() {
        UUID ndoleId = UUID.randomUUID();
        UUID bissapId = UUID.randomUUID();
        UUID autreId = UUID.randomUUID();

        // Commande terminée : 2 Ndolé + 1 Bissap
        Order terminee = order(OrderStatus.COMPLETED, "10500",
                item(ndoleId, 2, false), item(bissapId, 1, false));
        // Commande annulée : ses lignes ne comptent pas
        Order annulee = order(OrderStatus.CANCELLED, "5000", item(autreId, 5, false));
        // Commande en cours : ne compte pas dans le chiffre d'affaires
        Order enCours = order(OrderStatus.PREPARING, "3000", item(ndoleId, 1, false));

        when(orderRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(from, to))
                .thenReturn(List.of(terminee, annulee, enCours));
        when(dishRepository.findById(ndoleId)).thenReturn(Optional.of(dish("Ndolé")));
        when(dishRepository.findById(bissapId)).thenReturn(Optional.of(dish("Bissap")));

        StatisticsResponse stats = service.getStatistics(from, to);

        assertEquals(3, stats.totalOrders());
        assertEquals(1, stats.completedOrders());
        assertEquals(1, stats.cancelledOrders());
        assertEquals(0, stats.rejectedOrders());
        assertEquals(new BigDecimal("10500"), stats.revenue());
        assertEquals(2, stats.topDishes().size());
        assertEquals("Ndolé", stats.topDishes().get(0).dishName());
        assertEquals(2, stats.topDishes().get(0).quantity());
        assertEquals("Bissap", stats.topDishes().get(1).dishName());
    }

    @Test
    @DisplayName("Une ligne annulée n'est pas comptée dans les ventes")
    void ligneAnnuleeNonComptee() {
        UUID platId = UUID.randomUUID();
        Order terminee = order(OrderStatus.COMPLETED, "4500",
                item(platId, 3, true), item(platId, 1, false));

        when(orderRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(any(), any()))
                .thenReturn(List.of(terminee));
        when(dishRepository.findById(platId)).thenReturn(Optional.of(dish("Plat")));

        StatisticsResponse stats = service.getStatistics(from, to);

        assertEquals(1, stats.topDishes().size());
        assertEquals(1, stats.topDishes().get(0).quantity());
    }

    @Test
    @DisplayName("Un plat supprimé depuis la vente apparaît sous un nom de repli")
    void platInconnuNomDeRepli() {
        UUID platId = UUID.randomUUID();
        Order terminee = order(OrderStatus.COMPLETED, "1000", item(platId, 1, false));

        when(orderRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(any(), any()))
                .thenReturn(List.of(terminee));
        when(dishRepository.findById(platId)).thenReturn(Optional.empty());

        StatisticsResponse stats = service.getStatistics(from, to);

        assertTrue(stats.topDishes().get(0).dishName().contains("inconnu"));
    }

    @Test
    @DisplayName("Le temps moyen de préparation est calculé sur les commandes terminées")
    void tempsMoyenPreparation() {
        Order rapide = order(OrderStatus.COMPLETED, "1000", item(UUID.randomUUID(), 1, false));
        rapide.setCreatedAt(Instant.parse("2026-11-02T12:00:00Z"));
        rapide.setCompletedAt(Instant.parse("2026-11-02T12:10:00Z")); // 600 s
        Order lent = order(OrderStatus.COMPLETED, "1000", item(UUID.randomUUID(), 1, false));
        lent.setCreatedAt(Instant.parse("2026-11-02T12:00:00Z"));
        lent.setCompletedAt(Instant.parse("2026-11-02T12:20:00Z")); // 1200 s
        Order enCours = order(OrderStatus.PREPARING, "1000", item(UUID.randomUUID(), 1, false));

        when(orderRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(any(), any()))
                .thenReturn(List.of(rapide, lent, enCours));
        when(dishRepository.findById(any(UUID.class))).thenReturn(Optional.empty());

        StatisticsResponse stats = service.getStatistics(from, to);

        assertEquals(900L, stats.averagePreparationSeconds());
    }

    @Test
    @DisplayName("Sans commande terminée, le temps moyen de préparation reste null")
    void tempsMoyenPreparationAbsent() {
        when(orderRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(any(), any()))
                .thenReturn(List.of(order(OrderStatus.PREPARING, "1000", item(UUID.randomUUID(), 1, false))));
        when(dishRepository.findById(any(UUID.class))).thenReturn(Optional.empty());

        StatisticsResponse stats = service.getStatistics(from, to);

        assertNull(stats.averagePreparationSeconds());
    }

    private static Order order(OrderStatus status, String total, OrderItem... items) {
        Order order = new Order();
        order.setStatus(status);
        order.setTotal(new BigDecimal(total));
        order.setItems(new ArrayList<>(List.of(items)));
        return order;
    }

    private static OrderItem item(UUID dishId, int quantity, boolean cancelled) {
        OrderItem item = new OrderItem(UUID.randomUUID(), dishId, quantity, BigDecimal.TEN, null);
        item.setCancelled(cancelled);
        return item;
    }

    private static Dish dish(String name) {
        return new Dish(name, null, BigDecimal.TEN, null);
    }
}

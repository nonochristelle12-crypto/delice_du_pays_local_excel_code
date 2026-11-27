package com.lesdelicesdupays.backend.service.implementation;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.Comparator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.lesdelicesdupays.backend.dto.response.StatisticsResponse;
import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.model.Dish;
import com.lesdelicesdupays.backend.model.Order;
import com.lesdelicesdupays.backend.model.OrderItem;
import com.lesdelicesdupays.backend.repository.DishRepository;
import com.lesdelicesdupays.backend.repository.OrderRepository;
import com.lesdelicesdupays.backend.service.interfaces.StatisticsService;

/**
 * Service de calcul des statistiques pour l'admin sur une période donnée.
 * 
 * @throws ApiException(ErrorCode.VALIDATION_ERROR) si la période est invalide
 *         (from >= to ou durée supérieure à 1 an)
 */
@Service
public class StatisticsServiceImpl implements StatisticsService {

    private static final Logger log = LoggerFactory.getLogger(StatisticsServiceImpl.class);

    private static final long MAX_PERIOD_DAYS = 366; // 1 an maximum

    private final OrderRepository orderRepository;
    private final DishRepository dishRepository;

    public StatisticsServiceImpl(OrderRepository orderRepository, DishRepository dishRepository) {
        this.orderRepository = orderRepository;
        this.dishRepository = dishRepository;
    }

    @Override
    public StatisticsResponse getStatistics(Instant from, Instant to) {
        if (from == null || to == null) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "Les dates from et to sont obligatoires.");
        }
        if (from.isAfter(to)) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR,
                    "La date de début (from) doit être antérieure à la date de fin (to).");
        }
        if (Duration.between(from, to).toDays() > MAX_PERIOD_DAYS) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR,
                    "La période demandée dépasse " + MAX_PERIOD_DAYS + " jours : période maximale autorisée.");
        }

        // Commandes créées sur la période [from, to[
        List<Order> ordersInPeriod = orderRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(from, to);

        long totalOrders = ordersInPeriod.size();
        long completedOrders = ordersInPeriod.stream()
                .filter(order -> order.getStatus() == OrderStatus.COMPLETED).count();
        long cancelledOrders = ordersInPeriod.stream()
                .filter(order -> order.getStatus() == OrderStatus.CANCELLED).count();
        long rejectedOrders = ordersInPeriod.stream()
                .filter(order -> order.getStatus() == OrderStatus.REJECTED).count();

        // Temps moyen de préparation : uniquement les commandes terminées dont l'horodatage de fin est connu
        List<Order> completedWithTimestamp = ordersInPeriod.stream()
                .filter(order -> order.getStatus() == OrderStatus.COMPLETED && order.getCompletedAt() != null)
                .toList();
        Long averagePreparationSeconds = completedWithTimestamp.isEmpty() ? null
                : Math.round(completedWithTimestamp.stream()
                        .mapToLong(order -> Math.max(0,
                                Duration.between(order.getCreatedAt(), order.getCompletedAt()).getSeconds()))
                        .average()
                        .orElse(0));

        BigDecimal revenue = BigDecimal.ZERO;
        // Nombre total vendu par plat (commandes terminées, lignes non annulées)
        Map<UUID, Long> dishQuantity = new HashMap<>();
        for (Order order : ordersInPeriod) {
            if (order.getStatus() == OrderStatus.COMPLETED) {
                revenue = revenue.add(order.getTotal());
                for (OrderItem item : order.getItems()) {
                    if (!item.isCancelled()) {
                        dishQuantity.merge(item.getDishId(), (long) item.getQuantity(), Long::sum);
                    }
                }
            }
        }

        List<StatisticsResponse.DishSales> topDishes = dishQuantity.entrySet().stream()
                .sorted(Entry.comparingByValue(Comparator.reverseOrder()))
                .limit(5)
                .map(entry -> {
                    String dishName = dishRepository.findById(entry.getKey())
                            .map(Dish::getName).orElse("Plat inconnu");
                    return new StatisticsResponse.DishSales(entry.getKey(), dishName, entry.getValue());
                })
                .toList();

        return new StatisticsResponse(
                from,
                to,
                totalOrders,
                completedOrders,
                averagePreparationSeconds,
                cancelledOrders,
                rejectedOrders,
                revenue,
                topDishes
        );
    }
}

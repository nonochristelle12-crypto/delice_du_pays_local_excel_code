package com.lesdelicesdupays.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.service.implementation.OrderServiceImpl;

/**
 * Vérifie que seules les transitions du cycle de vie d'une commande sont autorisées.
 */
public class OrderTransitionTests {

    // Les 8 seules transitions autorisées, au format "de>vers"
    private static final Set<String> ALLOWED = Set.of(
            "PENDING>SENT_TO_KITCHEN", "PENDING>REJECTED", "PENDING>CANCELLED",
            "REJECTED>PENDING",
            "SENT_TO_KITCHEN>PREPARING", "SENT_TO_KITCHEN>CANCELLED",
            "PREPARING>COMPLETED", "PREPARING>CANCELLED");

    @Test
    void seulesLesTransitionsDuCycleDeVieSontAutorisees() {
        for (OrderStatus from : OrderStatus.values()) {
            for (OrderStatus to : OrderStatus.values()) { // teste toutes les combinaisons
                boolean expected = ALLOWED.contains(from + ">" + to);
                assertEquals(expected, OrderServiceImpl.isTransitionAllowed(from, to), from + " -> " + to);
            }
        }
    }
}
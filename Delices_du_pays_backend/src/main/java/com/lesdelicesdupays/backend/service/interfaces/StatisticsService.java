package com.lesdelicesdupays.backend.service.interfaces;

import java.time.Instant;

import com.lesdelicesdupays.backend.dto.response.StatisticsResponse;

/**
 * Contrat des statistiques de l'admin.
 */
public interface StatisticsService {

    /**
     * Calcule les statistiques sur une période [from, to[.
     * Erreur : VALIDATION_ERROR si from n'est pas antérieur à to ou si la période dépasse une durée maximale fixée dans l'implémentation.
     */
    StatisticsResponse getStatistics(Instant from, Instant to);
}
package com.lesdelicesdupays.backend.controller;

import java.time.Instant;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.response.StatisticsResponse;
import com.lesdelicesdupays.backend.security.AdminRoleResolver;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.service.interfaces.StatisticsService;

/**
 * API des statistiques (admin) : chiffre d'affaires, commandes et plats les plus vendus sur une période.
 * <p>
 * En développement (sécurité désactivée), fournir l'en-tête {@code X-Staff-Role: ADMIN}.
 */
@Validated
@RestController
public class StatisticsController {

    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    /**
     * Statistiques sur la période [from, to[ (ISO-8601, ex. 2026-11-01T00:00:00Z).
     * Erreur : 400 VALIDATION_ERROR si la période est absente, inversée ou dépasse un an.
     * Réponses : 200 statistiques | 400 période absente, invalide ou supérieure à 1 an | 401 rôle admin absent | 403 rôle insuffisant
     */
    @GetMapping("/api/admin/statistics")
    public StatisticsResponse getStatistics(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        return statisticsService.getStatistics(from, to);
    }
}

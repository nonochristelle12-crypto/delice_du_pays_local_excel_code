package com.lesdelicesdupays.backend.controller;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.response.CategoryResponse;
import com.lesdelicesdupays.backend.dto.response.DishResponse;
import com.lesdelicesdupays.backend.dto.response.MenuResponse;
import com.lesdelicesdupays.backend.dto.response.MenuSyncResponse;
import com.lesdelicesdupays.backend.service.interfaces.MenuService;

/**
 * API publique du menu (client) : consultation uniquement.
 * Toutes les réponses sont limitées au contenu publié (le personnel et l'admin utilisent leurs propres routes/rôles).
 */
@RestController
@RequestMapping("/api/menu")
public class MenuController {

    private final MenuService menuService; // injecté par constructeur : dépendances explicites, testable

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    /**
     * Menu complet pour la PWA : catégories, plats et options publiés, non archivés.
     * GET /api/menu
     * Réponses : 200 menu publié
     */
    @GetMapping
    public MenuResponse getPublishedMenu() {
        return menuService.getPublishedMenu();
    }

    /**
     * Catégories publiées, dans l'ordre d'affichage.
     * GET /api/menu/categories
     * Réponses : 200 catégories publiées
     */
    @GetMapping("/categories")
    public List<CategoryResponse> listPublishedCategories() {
        return menuService.listPublishedCategories();
    }

    /**
     * Plats publiés et disponibles d'une catégorie donnée (filtre du menu).
     * GET /api/menu/dishes?categoryId=xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
     * Le paramètre categoryId est obligatoire (400 propre via GlobalExceptionHandler sinon).
     * Réponses : 200 plats publiés | 400 categoryId manquant ou invalide
     */
    @GetMapping("/dishes")
    public List<DishResponse> listPublishedDishes(@RequestParam(required = true) UUID categoryId) {
        return menuService.listPublishedDishes(categoryId);
    }

    /**
     * Synchronisation hors-ligne du menu publié.
     * GET /api/menu/sync            → tout le menu (première synchronisation)
     * GET /api/menu/sync?since=...  → seulement ce qui a changé depuis cette date (ISO-8601)
     * <p>
     * Le client conserve {@code serverTime} et le renvoie dans {@code since} à la prochaine synchro.
     * Les éléments dépubliés ou archivés sont listés dans les champs {@code removed*}.
     * Réponses : 200 menu complet ou delta | 400 date since invalide
     */
    @GetMapping("/sync")
    public MenuSyncResponse syncPublishedMenu(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since) {
        return menuService.syncPublishedMenu(since);
    }
}

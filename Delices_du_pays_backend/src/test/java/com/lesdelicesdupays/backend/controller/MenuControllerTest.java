package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.lesdelicesdupays.backend.dto.response.CategoryResponse;
import com.lesdelicesdupays.backend.dto.response.DishResponse;
import com.lesdelicesdupays.backend.dto.response.MenuResponse;
import com.lesdelicesdupays.backend.dto.response.MenuSyncResponse;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.service.interfaces.MenuService;

/**
 * Tests HTTP du menu public : lecture seule, filtres et synchronisation delta.
 */
class MenuControllerTest {

    private MenuService menuService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        menuService = mock(MenuService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new MenuController(menuService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/menu renvoie le menu publié")
    void menuComplet() throws Exception {
        UUID categoryId = UUID.randomUUID();
        when(menuService.getPublishedMenu()).thenReturn(new MenuResponse(List.of(
                new MenuResponse.MenuCategory(category(categoryId), List.of()))));

        mockMvc.perform(get("/api/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories[0].category.id").value(categoryId.toString()));
    }

    @Test
    @DisplayName("GET /api/menu/categories renvoie les catégories publiées")
    void categories() throws Exception {
        when(menuService.listPublishedCategories()).thenReturn(List.of(category(UUID.randomUUID())));

        mockMvc.perform(get("/api/menu/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].published").value(true));
    }

    @Test
    @DisplayName("GET /api/menu/dishes exige categoryId (400 s'il manque)")
    void platsSansCategorie() throws Exception {
        mockMvc.perform(get("/api/menu/dishes"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
    }

    @Test
    @DisplayName("GET /api/menu/dishes avec un UUID invalide renvoie 400")
    void platsCategorieInvalide() throws Exception {
        mockMvc.perform(get("/api/menu/dishes").param("categoryId", "pas-un-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
    }

    @Test
    @DisplayName("GET /api/menu/dishes filtre sur la catégorie demandée")
    void platsDeLaCategorie() throws Exception {
        UUID categoryId = UUID.randomUUID();
        when(menuService.listPublishedDishes(categoryId)).thenReturn(List.of(dish(categoryId)));

        mockMvc.perform(get("/api/menu/dishes").param("categoryId", categoryId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].categoryId").value(categoryId.toString()))
                .andExpect(jsonPath("$[0].available").value(true));
    }

    @Test
    @DisplayName("GET /api/menu/sync sans date renvoie tout le menu")
    void syncComplete() throws Exception {
        when(menuService.syncPublishedMenu(isNull())).thenReturn(new MenuSyncResponse(
                Instant.now(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));

        mockMvc.perform(get("/api/menu/sync"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.removedDishIds").isEmpty());
    }

    @Test
    @DisplayName("GET /api/menu/sync?since transmet la date au service")
    void syncDelta() throws Exception {
        Instant since = Instant.parse("2026-11-22T10:00:00Z");
        when(menuService.syncPublishedMenu(any(Instant.class))).thenReturn(new MenuSyncResponse(
                Instant.now(), List.of(), List.of(), List.of(),
                List.of(UUID.randomUUID()), List.of(), List.of()));

        mockMvc.perform(get("/api/menu/sync").param("since", "2026-11-22T10:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.removedCategoryIds.length()").value(1));

        verify(menuService).syncPublishedMenu(since);
    }

    @Test
    @DisplayName("GET /api/menu/sync avec une date invalide renvoie 400")
    void syncDateInvalide() throws Exception {
        mockMvc.perform(get("/api/menu/sync").param("since", "hier"))
                .andExpect(status().isBadRequest());
    }

    private static CategoryResponse category(UUID id) {
        return new CategoryResponse(id, "Plats", 1, true, Instant.now());
    }

    private static DishResponse dish(UUID categoryId) {
        return new DishResponse(UUID.randomUUID(), "Poulet DG", "Poulet braisé", new BigDecimal("5000"),
                null, List.of(), true, true, categoryId, Instant.now());
    }
}

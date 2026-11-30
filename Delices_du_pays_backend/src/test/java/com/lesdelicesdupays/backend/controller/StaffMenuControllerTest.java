package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.lesdelicesdupays.backend.dto.response.AccompanimentResponse;
import com.lesdelicesdupays.backend.dto.response.CategoryResponse;
import com.lesdelicesdupays.backend.dto.response.DishResponse;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.service.interfaces.MenuService;

/**
 * Tests HTTP du menu côté personnel (DDP-65) : catalogue complet lisible par la brigade (SERVER, COOK)
 * et le gérant (ADMIN) ; rôle manquant (401) ou mal formé (400) refusé.
 */
class StaffMenuControllerTest {

    private MenuService menuService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        menuService = mock(MenuService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new StaffMenuController(menuService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @Test
    @DisplayName("Le cuisinier lit les catégories, y compris les non publiées")
    void categoriesPourCuisinier() throws Exception {
        when(menuService.listCategories()).thenReturn(List.of(category("Entrées", false)));

        mockMvc.perform(get("/api/staff/menu/categories").header("X-Staff-Role", "COOK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Entrées"))
                .andExpect(jsonPath("$[0].published").value(false));

        verify(menuService).listCategories();
    }

    @Test
    @DisplayName("Le gérant (ADMIN) lit les catégories")
    void categoriesPourAdmin() throws Exception {
        when(menuService.listCategories()).thenReturn(List.of(category("Plats", true)));

        mockMvc.perform(get("/api/staff/menu/categories").header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Plats"));

        verify(menuService).listCategories();
    }

    @Test
    @DisplayName("Le serveur lit les plats d'une catégorie, indisponibles et non publiés inclus")
    void platsPourServeurFiltresParCategorie() throws Exception {
        UUID categoryId = UUID.randomUUID();
        when(menuService.listDishes(categoryId)).thenReturn(List.of(dish("Poulet DG", false, false)));

        mockMvc.perform(get("/api/staff/menu/dishes")
                        .param("categoryId", categoryId.toString())
                        .header("X-Staff-Role", "SERVER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Poulet DG"))
                .andExpect(jsonPath("$[0].available").value(false))
                .andExpect(jsonPath("$[0].published").value(false));

        verify(menuService).listDishes(categoryId);
    }

    @Test
    @DisplayName("Sans categoryId, toute la carte est renvoyée")
    void platsSansFiltre() throws Exception {
        when(menuService.listDishes(null)).thenReturn(List.of(dish("Poisson braisé", true, true)));

        mockMvc.perform(get("/api/staff/menu/dishes").header("X-Staff-Role", "COOK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Poisson braisé"));

        verify(menuService).listDishes(null);
    }

    @Test
    @DisplayName("Sans rôle, la lecture du catalogue est refusée (401)")
    void sansRole() throws Exception {
        mockMvc.perform(get("/api/staff/menu/categories"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(menuService);
    }

    @Test
    @DisplayName("Un rôle inconnu est refusé (400)")
    void roleInconnu() throws Exception {
        mockMvc.perform(get("/api/staff/menu/dishes").header("X-Staff-Role", "MANAGER"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(menuService);
    }

    // ---------- DDP-66 : bascule de disponibilité ----------

    @Test
    @DisplayName("Le cuisinier met un plat en rupture (available=false)")
    void cuisinierMetEnRupture() throws Exception {
        UUID dishId = UUID.randomUUID();
        when(menuService.markDishUnavailable(dishId)).thenReturn(dish("Poulet DG", false, true));

        mockMvc.perform(patch("/api/staff/menu/dishes/{id}/availability", dishId)
                        .header("X-Staff-Role", "COOK")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));

        verify(menuService).markDishUnavailable(dishId);
    }

    @Test
    @DisplayName("Le gérant réactive un plat (available=true)")
    void adminReactive() throws Exception {
        UUID dishId = UUID.randomUUID();
        when(menuService.markDishAvailable(dishId)).thenReturn(dish("Poulet DG", true, true));

        mockMvc.perform(patch("/api/staff/menu/dishes/{id}/availability", dishId)
                        .header("X-Staff-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));

        verify(menuService).markDishAvailable(dishId);
    }

    @Test
    @DisplayName("Le serveur ne change pas la disponibilité (403)")
    void serveurRefuseSurDisponibilite() throws Exception {
        mockMvc.perform(patch("/api/staff/menu/dishes/{id}/availability", UUID.randomUUID())
                        .header("X-Staff-Role", "SERVER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":false}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(menuService);
    }

    @Test
    @DisplayName("Un corps sans available est refusé (400)")
    void availableAbsent() throws Exception {
        mockMvc.perform(patch("/api/staff/menu/dishes/{id}/availability", UUID.randomUUID())
                        .header("X-Staff-Role", "COOK")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(menuService);
    }

    // ---------- DDP-67 : accompagnements partagés ----------

    @Test
    @DisplayName("Le cuisinier lit la liste des accompagnements")
    void accompagnementsPourCuisinier() throws Exception {
        when(menuService.listAccompaniments()).thenReturn(List.of(accompaniment("Sans piment")));

        mockMvc.perform(get("/api/staff/menu/accompaniments").header("X-Staff-Role", "COOK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Sans piment"));

        verify(menuService).listAccompaniments();
    }

    @Test
    @DisplayName("Le cuisinier crée un accompagnement partagé (201)")
    void cuisinierCreeAccompagnement() throws Exception {
        when(menuService.createAccompaniment(any())).thenReturn(accompaniment("Plantains supplémentaires"));

        mockMvc.perform(post("/api/staff/menu/accompaniments")
                        .header("X-Staff-Role", "COOK")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Plantains supplémentaires\",\"extraPrice\":500}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Plantains supplémentaires"));

        verify(menuService).createAccompaniment(any());
    }

    @Test
    @DisplayName("Le serveur ne crée pas d'accompagnement (403)")
    void serveurNeCreePasAccompagnement() throws Exception {
        mockMvc.perform(post("/api/staff/menu/accompaniments")
                        .header("X-Staff-Role", "SERVER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Sans piment\"}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(menuService);
    }

    @Test
    @DisplayName("Un accompagnement sans nom est refusé (400)")
    void accompagnementSansNom() throws Exception {
        mockMvc.perform(post("/api/staff/menu/accompaniments")
                        .header("X-Staff-Role", "COOK")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(menuService);
    }

    @Test
    @DisplayName("Le gérant associe des accompagnements à un plat")
    void adminAssocieAccompagnements() throws Exception {
        UUID dishId = UUID.randomUUID();
        when(menuService.setDishAccompaniments(any(), any())).thenReturn(dish("Poulet DG", true, true));

        mockMvc.perform(put("/api/staff/menu/dishes/{id}/accompaniments", dishId)
                        .header("X-Staff-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accompanimentIds\":[\"" + UUID.randomUUID() + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Poulet DG"));

        verify(menuService).setDishAccompaniments(eq(dishId), any());
    }

    @Test
    @DisplayName("Le cuisinier retire un accompagnement (204)")
    void cuisinierRetireAccompagnement() throws Exception {
        UUID accompanimentId = UUID.randomUUID();

        mockMvc.perform(delete("/api/staff/menu/accompaniments/{id}", accompanimentId)
                        .header("X-Staff-Role", "COOK"))
                .andExpect(status().isNoContent());

        verify(menuService).deleteAccompaniment(accompanimentId);
    }

    private static CategoryResponse category(String name, boolean published) {
        return new CategoryResponse(UUID.randomUUID(), name, 1, published, Instant.now());
    }

    private static AccompanimentResponse accompaniment(String name) {
        return new AccompanimentResponse(UUID.randomUUID(), name, new BigDecimal("500"), true, true, Instant.now());
    }

    private static DishResponse dish(String name, boolean available, boolean published) {
        return new DishResponse(UUID.randomUUID(), name, "Description", new BigDecimal("5000"), null,
                List.of(), available, published, UUID.randomUUID(), Instant.now());
    }
}

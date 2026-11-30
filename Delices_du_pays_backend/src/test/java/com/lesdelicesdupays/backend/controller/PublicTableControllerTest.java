package com.lesdelicesdupays.backend.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.lesdelicesdupays.backend.dto.response.RestaurantTableResponse;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.service.interfaces.TableService;

/**
 * Tests HTTP de l'API publique des tables (DDP-52) : accessible sans rôle (ni client ni admin),
 * liste des tables actives et résolution d'un numéro de table.
 */
class PublicTableControllerTest {

    private TableService tableService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        tableService = mock(TableService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new PublicTableController(tableService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("La liste publique expose les tables actives sans aucun rôle")
    void listePubliqueSansRole() throws Exception {
        when(tableService.listTables(true)).thenReturn(List.of(table(3), table(4)));

        mockMvc.perform(get("/api/public/tables")) // aucun en-tête : route non-admin
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].number").value(3))
                .andExpect(jsonPath("$[1].number").value(4));

        verify(tableService).listTables(true);
    }

    @Test
    @DisplayName("Le numéro de table est résolu en tableId sans aucun rôle")
    void resolutionParNumero() throws Exception {
        when(tableService.getTableByNumber(4)).thenReturn(table(4));

        mockMvc.perform(get("/api/public/tables/by-number/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(4))
                .andExpect(jsonPath("$.id").isNotEmpty());

        verify(tableService).getTableByNumber(4);
    }

    @Test
    @DisplayName("Un numéro de table inconnu renvoie 404")
    void numeroInconnu() throws Exception {
        when(tableService.getTableByNumber(99))
                .thenThrow(new ApiException(ErrorCode.RESOURCE_NOT_FOUND, "Table n°99 introuvable."));

        mockMvc.perform(get("/api/public/tables/by-number/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    @DisplayName("Un numéro non numérique renvoie 400")
    void numeroNonNumerique() throws Exception {
        mockMvc.perform(get("/api/public/tables/by-number/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verifyNoInteractions(tableService);
    }

    private static RestaurantTableResponse table(int number) {
        return new RestaurantTableResponse(UUID.randomUUID(), number, "http://localhost/t/" + number,
                true, Instant.now());
    }
}

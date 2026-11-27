package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import com.lesdelicesdupays.backend.dto.request.RestaurantTableRequest;
import com.lesdelicesdupays.backend.dto.response.RestaurantTableResponse;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.service.interfaces.QrCodeService;
import com.lesdelicesdupays.backend.service.interfaces.TableService;

/**
 * Tests HTTP de la gestion des tables (admin uniquement).
 */
class TableControllerTest {

    private static final byte[] PNG_FACTICE = { (byte) 0x89, 'P', 'N', 'G' };

    private TableService tableService;
    private QrCodeService qrCodeService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        tableService = mock(TableService.class);
        qrCodeService = mock(QrCodeService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new TableController(tableService, qrCodeService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @Test
    @DisplayName("L'admin liste les tables actives")
    void adminListe() throws Exception {
        when(tableService.listTables(true)).thenReturn(List.of(table(4)));

        mockMvc.perform(get("/api/admin/tables").header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].number").value(4));
    }

    @Test
    @DisplayName("Sans rôle, la liste des tables est refusée (401)")
    void sansRole() throws Exception {
        mockMvc.perform(get("/api/admin/tables"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(tableService);
    }

    @Test
    @DisplayName("Un serveur n'accède pas à la gestion des tables (403)")
    void serveurRefuse() throws Exception {
        mockMvc.perform(get("/api/admin/tables").header("X-Staff-Role", "SERVER"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(tableService);
    }

    @Test
    @DisplayName("L'admin lit le détail d'une table")
    void adminDetail() throws Exception {
        UUID id = UUID.randomUUID();
        when(tableService.getTable(id)).thenReturn(table(4));

        mockMvc.perform(get("/api/admin/tables/{id}", id).header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(4));
    }

    @Test
    @DisplayName("L'admin crée une table")
    void adminCree() throws Exception {
        when(tableService.createTable(any(RestaurantTableRequest.class))).thenReturn(table(5));

        mockMvc.perform(post("/api/admin/tables")
                        .header("X-Staff-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"number\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(5));
    }

    @Test
    @DisplayName("Une table avec un numéro invalide est refusée (400)")
    void numeroInvalide() throws Exception {
        mockMvc.perform(post("/api/admin/tables")
                        .header("X-Staff-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"number\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(tableService);
    }

    @Test
    @DisplayName("L'admin modifie une table")
    void adminModifie() throws Exception {
        UUID id = UUID.randomUUID();
        when(tableService.updateTable(eq(id), any(RestaurantTableRequest.class))).thenReturn(table(6));

        mockMvc.perform(put("/api/admin/tables/{id}", id)
                        .header("X-Staff-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"number\":6,\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(6));
    }

    @Test
    @DisplayName("L'admin supprime une table (204)")
    void adminSupprime() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/admin/tables/{id}", id).header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isNoContent());

        verify(tableService).deleteTable(id);
    }

    @Test
    @DisplayName("L'admin télécharge le QR code d'une table en PNG")
    void adminTelechargeQrCode() throws Exception {
        UUID id = UUID.randomUUID();
        when(tableService.generateQRCode(id)).thenReturn(table(4));
        when(qrCodeService.genererPng(eq("http://localhost/t/4"), anyInt())).thenReturn(PNG_FACTICE);

        mockMvc.perform(get("/api/admin/tables/{id}/qr", id).header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.IMAGE_PNG_VALUE))
                .andExpect(header().string("Content-Disposition", "inline; filename=\"table-4-qr.png\""))
                .andExpect(content().bytes(PNG_FACTICE));
    }

    @Test
    @DisplayName("Une taille de QR code hors bornes est refusée (400)")
    void tailleQrCodeInvalide() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(get("/api/admin/tables/{id}/qr?size=10", id).header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verifyNoInteractions(tableService, qrCodeService);
    }

    @Test
    @DisplayName("Un serveur n'accède pas au QR code d'une table (403)")
    void serveurRefuseQrCode() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(get("/api/admin/tables/{id}/qr", id).header("X-Staff-Role", "SERVER"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(tableService, qrCodeService);
    }

    @Test
    @DisplayName("Le QR code d'une table inconnue renvoie 404")
    void qrCodeTableInconnue() throws Exception {
        UUID id = UUID.randomUUID();
        when(tableService.generateQRCode(id))
                .thenThrow(new ApiException(ErrorCode.RESOURCE_NOT_FOUND, "Table inconnue."));

        mockMvc.perform(get("/api/admin/tables/{id}/qr", id).header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));

        verifyNoInteractions(qrCodeService);
    }

    private static RestaurantTableResponse table(int number) {
        return new RestaurantTableResponse(UUID.randomUUID(), number, "http://localhost/t/" + number,
                true, Instant.now());
    }
}

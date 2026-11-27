package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

import com.lesdelicesdupays.backend.dto.request.CreateStaffRequest;
import com.lesdelicesdupays.backend.dto.request.ResetPasswordRequest;
import com.lesdelicesdupays.backend.dto.request.UpdateStaffRequest;
import com.lesdelicesdupays.backend.dto.response.UserResponse;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.service.interfaces.StaffService;

/**
 * Tests HTTP de la gestion des comptes du personnel (admin uniquement).
 */
class StaffControllerTest {

    private StaffService staffService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        staffService = mock(StaffService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new StaffController(staffService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @Test
    @DisplayName("L'admin liste les comptes")
    void adminListe() throws Exception {
        when(staffService.listStaff()).thenReturn(List.of(user()));

        mockMvc.perform(get("/api/admin/staff").header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].role").value("SERVER"));
    }

    @Test
    @DisplayName("Sans rôle admin, la liste est refusée (401)")
    void sansRole() throws Exception {
        mockMvc.perform(get("/api/admin/staff"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(staffService);
    }

    @Test
    @DisplayName("Un serveur n'accède pas à la gestion des comptes (403)")
    void serveurRefuse() throws Exception {
        mockMvc.perform(get("/api/admin/staff").header("X-Staff-Role", "SERVER"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(staffService);
    }

    @Test
    @DisplayName("L'admin lit le détail d'un compte")
    void adminDetail() throws Exception {
        UUID id = UUID.randomUUID();
        when(staffService.getStaff(id)).thenReturn(user());

        mockMvc.perform(get("/api/admin/staff/{id}", id).header("X-Staff-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("serveur1@lesdelicesdupays.cm"));
    }

    @Test
    @DisplayName("L'admin crée un compte")
    void adminCree() throws Exception {
        when(staffService.createStaff(any(CreateStaffRequest.class))).thenReturn(user());

        mockMvc.perform(post("/api/admin/staff")
                        .header("X-Staff-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Serveur Un\",\"email\":\"serveur1@lesdelicesdupays.cm\","
                                + "\"role\":\"SERVER\",\"temporaryPassword\":\"Delices2026!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Serveur Un"));
    }

    @Test
    @DisplayName("Un compte sans email valide est refusé (400)")
    void creationInvalide() throws Exception {
        mockMvc.perform(post("/api/admin/staff")
                        .header("X-Staff-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Serveur Un\",\"email\":\"pas-un-email\","
                                + "\"role\":\"SERVER\",\"temporaryPassword\":\"Delices2026!\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(staffService);
    }

    @Test
    @DisplayName("L'admin modifie un compte")
    void adminModifie() throws Exception {
        UUID id = UUID.randomUUID();
        when(staffService.updateStaff(eq(id), any(UpdateStaffRequest.class), any())).thenReturn(user());

        mockMvc.perform(put("/api/admin/staff/{id}", id)
                        .header("X-Staff-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Serveur Un\",\"role\":\"SERVER\",\"active\":false}"))
                .andExpect(status().isOk());

        verify(staffService).updateStaff(eq(id), any(UpdateStaffRequest.class), any());
    }

    @Test
    @DisplayName("L'admin réinitialise un mot de passe (204)")
    void adminReinitialise() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(post("/api/admin/staff/{id}/reset-password", id)
                        .header("X-Staff-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"temporaryPassword\":\"Nouveau2026!\"}"))
                .andExpect(status().isNoContent());

        verify(staffService).resetPassword(eq(id), any(ResetPasswordRequest.class));
    }

    @Test
    @DisplayName("Un mot de passe provisoire trop court est refusé (400)")
    void motDePasseTropCourt() throws Exception {
        mockMvc.perform(post("/api/admin/staff/{id}/reset-password", UUID.randomUUID())
                        .header("X-Staff-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"temporaryPassword\":\"court\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(staffService);
    }

    private static UserResponse user() {
        return new UserResponse(UUID.randomUUID(), "serveur1@lesdelicesdupays.cm", "Serveur Un", Role.SERVER,
                true, false, Instant.now(), null);
    }
}

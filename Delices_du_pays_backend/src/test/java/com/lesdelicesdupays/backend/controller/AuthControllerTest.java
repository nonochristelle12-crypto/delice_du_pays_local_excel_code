package com.lesdelicesdupays.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.lesdelicesdupays.backend.dto.request.ChangePasswordRequest;
import com.lesdelicesdupays.backend.dto.request.LoginRequest;
import com.lesdelicesdupays.backend.dto.response.AuthResponse;
import com.lesdelicesdupays.backend.dto.response.UserResponse;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.GlobalExceptionHandler;
import com.lesdelicesdupays.backend.model.User;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.service.interfaces.AuthService;

/**
 * Tests HTTP de l'authentification : connexion, déconnexion, profil et changement de mot de passe.
 */
class AuthControllerTest {

    private AuthService authService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        authService = mock(AuthService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("POST /login valide renvoie 200 avec le jeton et le profil")
    void connexionValide() throws Exception {
        UUID userId = UUID.randomUUID();
        UserResponse user = new UserResponse(userId, "admin@lesdelicesdupays.cm", "Admin", Role.ADMIN,
                true, false, Instant.now(), null);
        when(authService.login(any(LoginRequest.class)))
                .thenReturn(new AuthResponse("jeton-jwt", Instant.now().plusSeconds(3600), user));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@lesdelicesdupays.cm\",\"password\":\"Delices2026!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("jeton-jwt"))
                .andExpect(jsonPath("$.user.role").value("ADMIN"));
    }

    @Test
    @DisplayName("POST /login avec un email invalide renvoie 400 VALIDATION_ERROR")
    void emailInvalide() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"pas-un-email\",\"password\":\"Delices2026!\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details").isArray());
    }

    @Test
    @DisplayName("POST /login avec des identifiants erronés renvoie 401 UNAUTHORIZED")
    void identifiantsErrones() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new ApiException(ErrorCode.UNAUTHORIZED, "Email ou mot de passe incorrect."));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"inconnu@lesdelicesdupays.cm\",\"password\":\"MotDePasse123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("POST /login sans mot de passe renvoie 400 VALIDATION_ERROR")
    void motDePasseAbsent() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@lesdelicesdupays.cm\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    @DisplayName("POST /logout renvoie 204 sans contenu")
    void deconnexion() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("GET /me sans authentification renvoie 401")
    void profilSansAuthentification() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("GET /me authentifié renvoie le profil du compte connecté")
    void profilAuthentifie() throws Exception {
        StaffPrincipal principal = principal();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        when(authService.getProfile(principal.getId()))
                .thenReturn(new UserResponse(principal.getId(), principal.getUsername(), "Serveur",
                        Role.SERVER, true, false, Instant.now(), null));

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(principal.getUsername()))
                .andExpect(jsonPath("$.role").value("SERVER"));
    }

    @Test
    @DisplayName("POST /change-password sans authentification renvoie 401")
    void changementMotDePasseSansAuthentification() throws Exception {
        mockMvc.perform(post("/api/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"Ancien123\",\"newPassword\":\"Nouveau123\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /change-password authentifié renvoie 204 et transmet la demande au service")
    void changementMotDePasseAuthentifie() throws Exception {
        StaffPrincipal principal = principal();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));

        mockMvc.perform(post("/api/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"Ancien123\",\"newPassword\":\"Nouveau123\"}"))
                .andExpect(status().isNoContent());

        verify(authService).changePassword(eq(principal.getId()), any(ChangePasswordRequest.class));
    }

    @Test
    @DisplayName("POST /change-password avec un ancien mot de passe incorrect renvoie 401")
    void ancienMotDePasseIncorrect() throws Exception {
        StaffPrincipal principal = principal();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        doThrow(new ApiException(ErrorCode.UNAUTHORIZED, "Ancien mot de passe incorrect."))
                .when(authService).changePassword(eq(principal.getId()), any(ChangePasswordRequest.class));

        mockMvc.perform(post("/api/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"Faux12345\",\"newPassword\":\"Nouveau123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("POST /change-password avec un nouveau mot de passe trop court renvoie 400")
    void nouveauMotDePasseTropCourt() throws Exception {
        StaffPrincipal principal = principal();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));

        mockMvc.perform(post("/api/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"Ancien123\",\"newPassword\":\"court\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    private static StaffPrincipal principal() {
        User user = new User("serveur@lesdelicesdupays.cm", "hash", "Serveur", Role.SERVER);
        user.setId(UUID.randomUUID());
        return new StaffPrincipal(user);
    }
}

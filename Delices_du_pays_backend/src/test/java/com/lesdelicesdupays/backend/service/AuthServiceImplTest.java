package com.lesdelicesdupays.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.lesdelicesdupays.backend.dto.request.ChangePasswordRequest;
import com.lesdelicesdupays.backend.dto.request.LoginRequest;
import com.lesdelicesdupays.backend.dto.response.AuthResponse;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.model.User;
import com.lesdelicesdupays.backend.repository.UserRepository;
import com.lesdelicesdupays.backend.security.JwtService;
import com.lesdelicesdupays.backend.service.implementation.AuthServiceImpl;

/**
 * Tests unitaires de l'authentification du personnel, sans MongoDB.
 */
class AuthServiceImplTest {

    private UserRepository userRepository;
    private JwtService jwtService;
    private PasswordEncoder passwordEncoder;
    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        jwtService = mock(JwtService.class);
        passwordEncoder = mock(PasswordEncoder.class);
        service = new AuthServiceImpl(userRepository, jwtService, passwordEncoder);
    }

    @Test
    @DisplayName("Un email inconnu est refusé sans révéler la cause")
    void emailInconnuRefuse() {
        when(userRepository.findByEmail("inconnu@lesdelicesdupays.cm")).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class,
                () -> service.login(new LoginRequest("inconnu@lesdelicesdupays.cm", "MotDePasse123")));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    @DisplayName("Un compte désactivé ne peut pas se connecter")
    void compteDesactiveRefuse() {
        User user = user("serveur@lesdelicesdupays.cm", false);
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.login(new LoginRequest(user.getEmail(), "MotDePasse123")));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    @DisplayName("Un mauvais mot de passe est refusé")
    void mauvaisMotDePasseRefuse() {
        User user = user("serveur@lesdelicesdupays.cm", true);
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("mauvais", user.getPasswordHash())).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.login(new LoginRequest(user.getEmail(), "mauvais")));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    @DisplayName("Une connexion valide renvoie un jeton et met à jour la dernière connexion")
    void connexionValide() {
        User user = user("serveur@lesdelicesdupays.cm", true);
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("MotDePasse123", user.getPasswordHash())).thenReturn(true);
        when(jwtService.generateToken(user))
                .thenReturn(new JwtService.TokenInfo("jeton-jwt", Instant.now().plusSeconds(3600)));

        AuthResponse response = service.login(new LoginRequest(user.getEmail(), "MotDePasse123"));

        assertEquals("jeton-jwt", response.accessToken());
        assertEquals(user.getEmail(), response.user().email());
        verify(userRepository).save(user);
    }

    @Test
    @DisplayName("Changer de mot de passe avec un ancien mot de passe erroné est refusé")
    void ancienMotDePasseErroneRefuse() {
        User user = user("serveur@lesdelicesdupays.cm", true);
        user.setId(UUID.randomUUID());
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("faux", user.getPasswordHash())).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.changePassword(user.getId(), new ChangePasswordRequest("faux", "Nouveau123")));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Le nouveau mot de passe doit être différent de l'ancien")
    void nouveauMotDePasseIdentiqueRefuse() {
        User user = user("serveur@lesdelicesdupays.cm", true);
        user.setId(UUID.randomUUID());
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("MotDePasse123", user.getPasswordHash())).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.changePassword(user.getId(),
                        new ChangePasswordRequest("MotDePasse123", "MotDePasse123")));
        assertEquals(ErrorCode.BUSINESS_RULE_VIOLATION, ex.getErrorCode());
    }

    @Test
    @DisplayName("Un changement valide hache le nouveau mot de passe et lève l'obligation de changement")
    void changementValide() {
        User user = user("serveur@lesdelicesdupays.cm", true);
        user.setId(UUID.randomUUID());
        user.setMustChangePassword(true);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("MotDePasse123", user.getPasswordHash())).thenReturn(true);
        when(passwordEncoder.encode("Nouveau123")).thenReturn("nouveau-hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        service.changePassword(user.getId(), new ChangePasswordRequest("MotDePasse123", "Nouveau123"));

        assertEquals("nouveau-hash", user.getPasswordHash());
        assertFalse(user.isMustChangePassword());
    }

    private User user(String email, boolean active) {
        User user = new User(email, "hash", "Nom", Role.SERVER);
        user.setActive(active);
        return user;
    }
}

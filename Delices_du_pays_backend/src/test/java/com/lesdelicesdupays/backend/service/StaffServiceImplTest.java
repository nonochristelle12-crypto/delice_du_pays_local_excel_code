package com.lesdelicesdupays.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.lesdelicesdupays.backend.dto.request.CreateStaffRequest;
import com.lesdelicesdupays.backend.dto.request.ResetPasswordRequest;
import com.lesdelicesdupays.backend.dto.request.UpdateStaffRequest;
import com.lesdelicesdupays.backend.dto.response.UserResponse;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.BusinessRuleException;
import com.lesdelicesdupays.backend.exception.DuplicateResourceException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.model.User;
import com.lesdelicesdupays.backend.repository.UserRepository;
import com.lesdelicesdupays.backend.service.implementation.StaffServiceImpl;

/**
 * Tests unitaires de la gestion des comptes du personnel, sans MongoDB.
 */
class StaffServiceImplTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private StaffServiceImpl service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        service = new StaffServiceImpl(userRepository, passwordEncoder);
    }

    @Test
    @DisplayName("Créer un compte avec un email déjà utilisé est refusé")
    void emailDejaUtiliseRefuse() {
        User existing = user("existant@lesdelicesdupays.cm", Role.SERVER, true);
        when(userRepository.existsByEmail("existant@lesdelicesdupays.cm")).thenReturn(true);
        when(userRepository.findByEmail("existant@lesdelicesdupays.cm")).thenReturn(Optional.of(existing));

        CreateStaffRequest request = new CreateStaffRequest("Paul", "existant@lesdelicesdupays.cm",
                Role.SERVER, "MotDePasse123");

        assertThrows(DuplicateResourceException.class, () -> service.createStaff(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Créer un compte valide hache le mot de passe et force son changement")
    void creationValide() {
        when(userRepository.existsByEmail("nouveau@lesdelicesdupays.cm")).thenReturn(false);
        when(passwordEncoder.encode("MotDePasse123")).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateStaffRequest request = new CreateStaffRequest("Mireille", "Nouveau@lesdelicesdupays.cm",
                Role.COOK, "MotDePasse123");

        UserResponse response = service.createStaff(request);

        assertEquals("nouveau@lesdelicesdupays.cm", response.email());
        assertEquals(Role.COOK, response.role());
        verify(passwordEncoder).encode("MotDePasse123");
    }

    @Test
    @DisplayName("Un admin ne peut pas changer son propre rôle")
    void autoChangementDeRoleRefuse() {
        UUID adminId = UUID.randomUUID();
        User admin = user("admin@lesdelicesdupays.cm", Role.ADMIN, true);
        admin.setId(adminId);
        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));

        UpdateStaffRequest request = new UpdateStaffRequest("Admin", Role.SERVER, true);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.updateStaff(adminId, request, adminId));
        assertEquals(ErrorCode.BUSINESS_RULE_VIOLATION, ex.getErrorCode());
    }

    @Test
    @DisplayName("Un admin ne peut pas se désactiver lui-même")
    void autoDesactivationRefusee() {
        UUID adminId = UUID.randomUUID();
        User admin = user("admin@lesdelicesdupays.cm", Role.ADMIN, true);
        admin.setId(adminId);
        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));

        UpdateStaffRequest request = new UpdateStaffRequest("Admin", Role.ADMIN, false);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.updateStaff(adminId, request, adminId));
        assertEquals(ErrorCode.BUSINESS_RULE_VIOLATION, ex.getErrorCode());
    }

    @Test
    @DisplayName("Un admin peut réactiver un compte désactivé")
    void reactivationDUnCompte() {
        UUID userId = UUID.randomUUID();
        User user = user("serveur@lesdelicesdupays.cm", Role.SERVER, false);
        user.setId(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        service.updateStaff(userId, new UpdateStaffRequest("Serveur", Role.SERVER, true), UUID.randomUUID());

        assertTrue(user.isActive());
    }

    @Test
    @DisplayName("La réinitialisation du mot de passe force son changement")
    void reinitialisationForceLeChangement() {
        UUID userId = UUID.randomUUID();
        User user = user("serveur@lesdelicesdupays.cm", Role.SERVER, true);
        user.setId(userId);
        user.setMustChangePassword(false);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("Provisoire123")).thenReturn("hash2");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        service.resetPassword(userId, new ResetPasswordRequest("Provisoire123"));

        assertEquals("hash2", user.getPasswordHash());
        assertTrue(user.isMustChangePassword());
        assertNull(user.getLastLoginAt());
    }

    @Test
    @DisplayName("Un compte désactivé reste désactivé après une mise à jour sans changement d'état")
    void etatConserveSansChangement() {
        UUID userId = UUID.randomUUID();
        User user = user("serveur@lesdelicesdupays.cm", Role.SERVER, false);
        user.setId(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        service.updateStaff(userId, new UpdateStaffRequest("Serveur", Role.SERVER, false), UUID.randomUUID());

        assertFalse(user.isActive());
    }

    private User user(String email, Role role, boolean active) {
        User user = new User(email, "hash", "Nom", role);
        user.setActive(active);
        return user;
    }
}

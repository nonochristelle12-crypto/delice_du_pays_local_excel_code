package com.lesdelicesdupays.backend.service.implementation;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.lesdelicesdupays.backend.dto.request.CreateStaffRequest;
import com.lesdelicesdupays.backend.dto.request.ResetPasswordRequest;
import com.lesdelicesdupays.backend.dto.request.UpdateStaffRequest;
import com.lesdelicesdupays.backend.dto.response.UserResponse;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.BusinessRuleException;
import com.lesdelicesdupays.backend.exception.DuplicateResourceException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.ResourceNotFoundException;
import com.lesdelicesdupays.backend.mapper.UserMapper;
import com.lesdelicesdupays.backend.model.User;
import com.lesdelicesdupays.backend.repository.UserRepository;
import com.lesdelicesdupays.backend.service.interfaces.StaffService;

/**
 * Gestion des comptes du personnel (admin uniquement).
 * Politique : un compte n'est JAMAIS supprimé (il est référencé par les appels, propositions et validations) ; il est désactivé.
 */
@Service
public class StaffServiceImpl implements StaffService {

    private static final Logger log = LoggerFactory.getLogger(StaffServiceImpl.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public StaffServiceImpl(UserRepository userRepository,
                            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserResponse createStaff(CreateStaffRequest request) {
        String email = request.email().trim().toLowerCase();

        // Un email est unique : erreur propre (message adapté si le compte existant est désactivé)
        if (userRepository.existsByEmail(email)) {
            User existing = userRepository.findByEmail(email)
                    .orElseThrow(() -> new DuplicateResourceException("Un compte avec cet email existe déjà."));
            String state = existing.isActive() ? "actif" : "désactivé";
            throw new DuplicateResourceException(
                    "Un compte avec cet email existe déjà et est " + state
                            + " : réactivez-le plutôt que de le recréer.");
        }

        User user = new User();
        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setRole(request.role());
        user.setPasswordHash(passwordEncoder.encode(request.temporaryPassword()));
        user.setMustChangePassword(true);
        user.setActive(true); // le compte est actif : il doit juste changer son mot de passe à la connexion
        user.setCreatedAt(Instant.now());
        User saved = userRepository.save(user);
        log.info("Compte personnel créé : {} (rôle {})", email, request.role());
        return UserMapper.toResponse(saved);
    }

    @Override
    public UserResponse updateStaff(UUID userId, UpdateStaffRequest request, UUID actorId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));

        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
        }

        if (request.role() != null) {
            // Un admin ne peut pas se changer son propre rôle via cette route
            if (userId.equals(actorId) && request.role() != Role.ADMIN) {
                throw new BusinessRuleException(ErrorCode.BUSINESS_RULE_VIOLATION,
                        "Un admin ne peut pas changer son propre rôle via cette route.");
            }
            user.setRole(request.role());
        }

        if (request.active() != null) {
            // Un admin ne peut pas se désactiver lui-même
            if (!request.active() && userId.equals(actorId)) {
                throw new BusinessRuleException(ErrorCode.BUSINESS_RULE_VIOLATION,
                        "Un admin ne peut pas se désactiver lui-même.");
            }
            // Permet aussi la réactivation d'un compte désactivé (PUT /api/admin/staff/{id})
            user.setActive(request.active());
        }

        return UserMapper.toResponse(userRepository.save(user));
    }

    @Override
    public void resetPassword(UUID userId, ResetPasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));
        user.setPasswordHash(passwordEncoder.encode(request.temporaryPassword()));
        user.setMustChangePassword(true);
        userRepository.save(user);
    }

    @Override
    public List<UserResponse> listStaff() {
        return userRepository.findAll().stream()
                .map(UserMapper::toResponse)
                .toList();
    }

    @Override
    public UserResponse getStaff(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));
        return UserMapper.toResponse(user);
    }
}

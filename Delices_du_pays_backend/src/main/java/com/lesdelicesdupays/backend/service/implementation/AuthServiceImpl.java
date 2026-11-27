package com.lesdelicesdupays.backend.service.implementation;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.lesdelicesdupays.backend.dto.request.ChangePasswordRequest;
import com.lesdelicesdupays.backend.dto.request.LoginRequest;
import com.lesdelicesdupays.backend.dto.response.AuthResponse;
import com.lesdelicesdupays.backend.dto.response.UserResponse;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.ResourceNotFoundException;
import com.lesdelicesdupays.backend.mapper.UserMapper;
import com.lesdelicesdupays.backend.model.User;
import com.lesdelicesdupays.backend.repository.UserRepository;
import com.lesdelicesdupays.backend.security.JwtService;
import com.lesdelicesdupays.backend.service.interfaces.AuthService;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public AuthServiceImpl(UserRepository userRepository,
                           JwtService jwtService,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        Optional<User> userOpt = userRepository.findByEmail(email);

        User user;
        if (userOpt.isEmpty() || !userOpt.get().isActive()) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "Identifiants incorrects.");
        } else {
            user = userOpt.get();
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "Identifiants incorrects.");
        }

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        JwtService.TokenInfo token = jwtService.generateToken(user);
        UserResponse userDto = UserMapper.toResponse(user);
        return new AuthResponse(token.token(), token.expiresAt(), userDto);
    }

    @Override
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));

        if (!user.isActive()) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "Compte désactivé.");
        }

        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "L'ancien mot de passe est incorrect.");
        }

        if (request.newPassword().equals(request.oldPassword())) {
            throw new ApiException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Le nouveau mot de passe ne doit pas être identique à l'ancien.");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);
    }

    @Override
    public UserResponse getProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));
        return UserMapper.toResponse(user);
    }
}

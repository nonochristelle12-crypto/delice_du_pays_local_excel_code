package com.lesdelicesdupays.backend.security;

import java.util.UUID;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.lesdelicesdupays.backend.model.User;
import com.lesdelicesdupays.backend.repository.UserRepository;

/**
 * Charge un compte du personnel à partir de son identifiant (le texte est l'UUID du compte, pas l'email).
 */
@Service // bean géré par Spring, injectable ailleurs
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String userId) throws UsernameNotFoundException {
        UUID id;
        try {
            id = UUID.fromString(userId);
        } catch (IllegalArgumentException e) {
            throw new UsernameNotFoundException("Identifiant invalide");
        }
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("Compte introuvable"));
        return new StaffPrincipal(user);
    }
}
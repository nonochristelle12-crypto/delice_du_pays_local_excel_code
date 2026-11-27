package com.lesdelicesdupays.backend.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Configuration du hachage des mots de passe.
 */
@Configuration
public class PasswordConfig {

    @Bean // l'objet renvoyé devient un bean injectable (AuthService, StaffService...)
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(); // limite de 72 caractères, déjà imposée dans LoginRequest
    }
}
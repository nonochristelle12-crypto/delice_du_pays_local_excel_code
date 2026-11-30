package com.lesdelicesdupays.backend.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Règles d'accès de l'API : actives seulement si app.security.enabled=true.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtService jwtService,
                                                   CustomUserDetailsService userDetailsService,
                                                   RestAuthEntryPoint authEntryPoint,
                                                   RestAccessDeniedHandler accessDeniedHandler,
                                                   @Value("${app.security.enabled:false}") boolean securityEnabled) throws Exception {

        JwtAuthFilter jwtAuthFilter = new JwtAuthFilter(jwtService, userDetailsService); // créé ici, volontairement pas un @Bean

        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    if (securityEnabled) { // règles réelles
                        auth.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                                // Documentation OpenAPI / Swagger UI (DDP-33) : lecture seule, sans secret
                                .requestMatchers("/v3/api-docs", "/v3/api-docs/**").permitAll()
                                .requestMatchers("/swagger-ui.html", "/swagger-ui/**").permitAll()
                                .requestMatchers("/api/auth/login").permitAll()
                                .requestMatchers("/api/public/**").permitAll()
                                // Menu public (PWA client) et KDS temps réel
                                .requestMatchers(HttpMethod.GET, "/api/menu/**").permitAll()
                                .requestMatchers("/kds/**").permitAll()
                                // Le client n'a pas de compte : ses routes sont protégées par le jeton de session
                                // vérifié dans les contrôleurs (Authorization: Bearer <jeton>), pas par Spring Security.
                                .requestMatchers("/api/client/**").permitAll()
                                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                                // DDP-65 : la brigade (SERVER, COOK) et le gérant (ADMIN) accèdent au menu côté staff
                                .requestMatchers("/api/staff/**").hasAnyRole("SERVER", "COOK", "ADMIN")
                                .anyRequest().authenticated();
                    } else { // mode développement : tout est ouvert
                        auth.anyRequest().permitAll();
                    }
                })
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(authEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
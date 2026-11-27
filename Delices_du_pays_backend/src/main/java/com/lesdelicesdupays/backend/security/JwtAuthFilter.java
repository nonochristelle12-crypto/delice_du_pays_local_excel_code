package com.lesdelicesdupays.backend.security;

import java.io.IOException;
import java.util.UUID;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Authentifie le personnel à partir du jeton JWT de l'en-tête Authorization.
 */
public class JwtAuthFilter extends OncePerRequestFilter { // OncePerRequestFilter : exécuté une seule fois par requête

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    public JwtAuthFilter(JwtService jwtService, CustomUserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            String token = header.substring(BEARER_PREFIX.length()).trim();
            jwtService.extractUserId(token).ifPresent(userId -> authenticate(userId, request));
        }
        chain.doFilter(request, response); // la requête continue toujours vers la suite
    }

    private void authenticate(UUID userId, HttpServletRequest request) {
        try {
            UserDetails user = userDetailsService.loadUserByUsername(userId.toString());
            if (!user.isEnabled()) {
                return; // compte désactivé : accès coupé immédiatement, même avec un jeton encore valide
            }
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication); // « cette requête est faite par ce compte »
        } catch (UsernameNotFoundException e) {
            // compte inexistant : on n'authentifie personne
        }
    }
}
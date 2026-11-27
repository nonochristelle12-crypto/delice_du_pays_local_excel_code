package com.lesdelicesdupays.backend.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import com.lesdelicesdupays.backend.model.User;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

/**
 * Création et vérification des jetons JWT du personnel (signature HS256).
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final long expirationMinutes;

    public JwtService(@Value("${app.jwt.secret}") String secret, // lu dans application.properties
                      @Value("${app.jwt.expiration-minutes}") long expirationMinutes) {
        if (secret == null || secret.length() < 32) { // HS256 exige une clé d'au moins 256 bits
            throw new IllegalStateException("app.jwt.secret doit contenir au moins 32 caractères (variable JWT_SECRET).");
        }
        if (secret.startsWith("dev-only")) {
            log.warn("Le secret JWT de développement est utilisé : définissez JWT_SECRET en production.");
        }
        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key)); // signe les jetons
        this.decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build(); // vérifie signature ET expiration
        this.expirationMinutes = expirationMinutes;
    }

    /** Jeton et sa date d'expiration. */
    public record TokenInfo(String token, Instant expiresAt) {
    }

    /** Crée un jeton pour ce compte. */
    public TokenInfo generateToken(User user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(expirationMinutes, ChronoUnit.MINUTES);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString()) // « sub » : à qui appartient le jeton
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim("role", user.getRole().name()) // informatif seulement
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenInfo(token, expiresAt);
    }

    /** Renvoie l'id du compte si le jeton est valide (bonne signature, non expiré), sinon un Optional vide. */
    public Optional<UUID> extractUserId(String token) {
        try {
            Jwt jwt = decoder.decode(token); // lève JwtException si le jeton est falsifié ou expiré
            return Optional.of(UUID.fromString(jwt.getSubject()));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty(); // on ne dit pas pourquoi : jamais d'indice à un attaquant
        }
    }
}
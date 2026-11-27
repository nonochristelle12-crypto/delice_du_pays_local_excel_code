package com.lesdelicesdupays.backend.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.model.User;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

/**
 * Tests de la chaîne JWT : génération, signature, expiration et entrées invalides.
 */
class JwtServiceTest {

    private static final String SECRET = "test-only-secret-not-a-real-secret-0123456789abcdef";
    private static final String OTHER_SECRET = "another-test-secret-not-a-real-secret-0123456789";

    @Test
    @DisplayName("Un jeton généré est relu et restitue l'identifiant du compte")
    void jetonValide() {
        JwtService service = new JwtService(SECRET, 60);
        User user = user();

        JwtService.TokenInfo token = service.generateToken(user);

        assertTrue(token.expiresAt().isAfter(java.time.Instant.now()));
        assertEquals(Optional.of(user.getId()), service.extractUserId(token.token()));
    }

    @Test
    @DisplayName("Un jeton signé avec un autre secret est refusé")
    void signatureEtrangereRefusee() {
        User user = user();
        String token = new JwtService(SECRET, 60).generateToken(user).token();

        assertFalse(new JwtService(OTHER_SECRET, 60).extractUserId(token).isPresent());
    }

    @Test
    @DisplayName("Un jeton expiré est refusé")
    void jetonExpireRefuse() {
        // JwtClaimsSet refuse expiresAt <= issuedAt : on fabrique un jeton déjà expiré avec le même secret
        SecretKey key = new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        Instant issuedAt = Instant.now().minus(2, ChronoUnit.HOURS);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(UUID.randomUUID().toString())
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plus(1, ChronoUnit.HOURS))
                .build();
        String token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        assertFalse(new JwtService(SECRET, 60).extractUserId(token).isPresent());
    }

    @Test
    @DisplayName("Un jeton mal formé est refusé sans exception")
    void jetonMalFormeRefuse() {
        JwtService service = new JwtService(SECRET, 60);

        assertFalse(service.extractUserId("ceci-n-est-pas-un-jeton").isPresent());
        assertFalse(service.extractUserId("").isPresent());
    }

    @Test
    @DisplayName("Un secret de moins de 32 caractères est refusé au démarrage")
    void secretTropCourtRefuse() {
        assertThrows(IllegalStateException.class, () -> new JwtService("trop-court", 60));
    }

    private static User user() {
        User user = new User("staff@lesdelicesdupays.cm", "hash", "Staff", Role.SERVER);
        user.setId(UUID.randomUUID());
        return user;
    }
}

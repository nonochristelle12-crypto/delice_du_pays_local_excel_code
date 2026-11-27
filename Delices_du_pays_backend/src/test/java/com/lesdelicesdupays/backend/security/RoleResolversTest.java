package com.lesdelicesdupays.backend.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.model.User;

/**
 * Tests des résolveurs de rôle et d'identité : jeton prioritaire, repli sur les en-têtes en développement,
 * et refus explicites (401 / 400 / 403).
 */
class RoleResolversTest {

    // ---------- StaffRoleResolver ----------

    @Test
    @DisplayName("Le rôle du jeton est prioritaire sur l'en-tête")
    void roleDuJetonPrioritaire() {
        assertEquals(Role.COOK, StaffRoleResolver.resolve(principal(Role.COOK), "SERVER"));
    }

    @Test
    @DisplayName("Sans jeton, l'en-tête X-Staff-Role est accepté (insensible à la casse)")
    void repliSurLEntete() {
        assertEquals(Role.SERVER, StaffRoleResolver.resolve(null, " server "));
    }

    @Test
    @DisplayName("Sans jeton ni en-tête, le rôle est refusé avec 401")
    void roleManquant() {
        ApiException ex = assertThrows(ApiException.class, () -> StaffRoleResolver.resolve(null, null));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    @DisplayName("Un rôle inconnu est refusé avec 400")
    void roleInconnu() {
        ApiException ex = assertThrows(ApiException.class, () -> StaffRoleResolver.resolve(null, "CHEF"));
        assertEquals(ErrorCode.INVALID_PARAMETER, ex.getErrorCode());
    }

    @Test
    @DisplayName("L'admin n'accède pas aux routes KDS avec 403")
    void adminRefuseSurKds() {
        ApiException ex = assertThrows(ApiException.class, () -> StaffRoleResolver.resolve(null, "ADMIN"));
        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
    }

    // ---------- AdminRoleResolver ----------

    @Test
    @DisplayName("Un administrateur authentifié est accepté")
    void adminAuthentifieAccepte() {
        assertDoesNotThrow(() -> AdminRoleResolver.requireAdmin(principal(Role.ADMIN), null));
    }

    @Test
    @DisplayName("Un serveur authentifié est refusé sur les routes admin (403)")
    void serveurRefuseSurAdmin() {
        ApiException ex = assertThrows(ApiException.class,
                () -> AdminRoleResolver.requireAdmin(principal(Role.SERVER), null));
        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
    }

    @Test
    @DisplayName("En développement, X-Staff-Role: ADMIN est accepté")
    void repliAdminEntete() {
        assertDoesNotThrow(() -> AdminRoleResolver.requireAdmin(null, "admin"));
    }

    @Test
    @DisplayName("En développement, un rôle non admin est refusé (403)")
    void repliAdminRefuseAutreRole() {
        ApiException ex = assertThrows(ApiException.class,
                () -> AdminRoleResolver.requireAdmin(null, "SERVER"));
        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
    }

    @Test
    @DisplayName("Sans rôle admin, la requête est refusée avec 401")
    void adminManquant() {
        ApiException ex = assertThrows(ApiException.class,
                () -> AdminRoleResolver.requireAdmin(null, null));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    @DisplayName("Un rôle admin mal formé est refusé avec 400")
    void adminMalForme() {
        ApiException ex = assertThrows(ApiException.class,
                () -> AdminRoleResolver.requireAdmin(null, "SUPER-ADMIN"));
        assertEquals(ErrorCode.INVALID_PARAMETER, ex.getErrorCode());
    }

    // ---------- StaffIdResolver ----------

    @Test
    @DisplayName("L'identifiant du jeton est prioritaire sur l'en-tête")
    void idDuJetonPrioritaire() {
        StaffPrincipal principal = principal(Role.SERVER);
        assertEquals(principal.getId(), StaffIdResolver.resolve(principal, UUID.randomUUID().toString()));
    }

    @Test
    @DisplayName("Sans jeton, l'en-tête X-Staff-Id est accepté")
    void repliIdEntete() {
        UUID id = UUID.randomUUID();
        assertEquals(id, StaffIdResolver.resolve(null, id.toString()));
    }

    @Test
    @DisplayName("Sans identifiant, la requête est refusée avec 401")
    void idManquant() {
        ApiException ex = assertThrows(ApiException.class, () -> StaffIdResolver.resolve(null, "  "));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    @DisplayName("Un identifiant non UUID est refusé avec 400")
    void idMalForme() {
        ApiException ex = assertThrows(ApiException.class, () -> StaffIdResolver.resolve(null, "abc"));
        assertEquals(ErrorCode.INVALID_PARAMETER, ex.getErrorCode());
    }

    private static StaffPrincipal principal(Role role) {
        User user = new User("staff@lesdelicesdupays.cm", "hash", "Staff", role);
        user.setId(UUID.randomUUID());
        return new StaffPrincipal(user);
    }
}

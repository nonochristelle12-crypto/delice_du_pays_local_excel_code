package com.lesdelicesdupays.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.request.RestaurantTableRequest;
import com.lesdelicesdupays.backend.dto.response.RestaurantTableResponse;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.security.AdminRoleResolver;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.service.interfaces.QrCodeService;
import com.lesdelicesdupays.backend.service.interfaces.TableService;

import jakarta.validation.Valid;

/**
 * Gestion des tables du restaurant (admin).
 * <p>
 * En développement (sécurité désactivée), fournir l'en-tête {@code X-Staff-Role: ADMIN}.
 */
@Validated
@RestController
@RequestMapping("/api/admin/tables")
public class TableController {

    private final TableService tableService;
    private final QrCodeService qrCodeService;

    public TableController(TableService tableService, QrCodeService qrCodeService) {
        this.tableService = tableService;
        this.qrCodeService = qrCodeService;
    }

    /**
     * Liste les tables du restaurant (GET /api/admin/tables).
     * Réponses : 200 liste | 401 rôle admin absent | 403 rôle insuffisant.
     */
    @GetMapping
    public ResponseEntity<List<RestaurantTableResponse>> listTables(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        return ResponseEntity.ok(tableService.listTables(true));
    }

    /**
     * Retourne le détail d'une table (GET /api/admin/tables/{id}).
     * Réponses : 200 table | 401 rôle admin absent | 403 rôle insuffisant | 404 table inconnue.
     */
    @GetMapping("/{id}")
    public ResponseEntity<RestaurantTableResponse> getTable(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @PathVariable("id") UUID id) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        return ResponseEntity.ok(tableService.getTable(id));
    }

    /**
     * Crée une table (POST /api/admin/tables).
     * Réponses : 200 table créée | 400 numéro ou corps invalide | 401 rôle admin absent
     * | 403 rôle insuffisant | 409 numéro de table déjà utilisé.
     */
    @PostMapping
    public ResponseEntity<RestaurantTableResponse> createTable(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @Valid @RequestBody RestaurantTableRequest request) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        return ResponseEntity.ok(tableService.createTable(request));
    }

    /**
     * Modifie une table (PUT /api/admin/tables/{id}).
     * Réponses : 200 table modifiée | 400 corps invalide | 401 rôle admin absent
     * | 403 rôle insuffisant | 404 table inconnue | 409 numéro déjà utilisé.
     */
    @PutMapping("/{id}")
    public ResponseEntity<RestaurantTableResponse> updateTable(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @PathVariable("id") UUID id,
            @Valid @RequestBody RestaurantTableRequest request) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        return ResponseEntity.ok(tableService.updateTable(id, request));
    }

    /**
     * Supprime une table (DELETE /api/admin/tables/{id}).
     * Réponses : 204 supprimée | 401 rôle admin absent | 403 rôle insuffisant | 404 table inconnue.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTable(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @PathVariable("id") UUID id) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        tableService.deleteTable(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Renvoie l'image PNG du QR code d'une table (GET /api/admin/tables/{id}/qr).
     * Le QR code contient l'adresse du frontend pour cette table (ex. {@code http://localhost:5173/t/4})
     * et peut être imprimé ou téléchargé tel quel.
     * Réponses : 200 image PNG | 400 taille invalide | 401 rôle admin absent
     * | 403 rôle insuffisant | 404 table inconnue.
     */
    @GetMapping(value = "/{id}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> tableQrCode(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @PathVariable("id") UUID id,
            @RequestParam(value = "size", defaultValue = "" + QrCodeService.TAILLE_PAR_DEFAUT) int size) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        if (size < QrCodeService.TAILLE_MIN || size > QrCodeService.TAILLE_MAX) {
            throw new ApiException(ErrorCode.INVALID_PARAMETER, "La taille du QR code doit être comprise entre "
                    + QrCodeService.TAILLE_MIN + " et " + QrCodeService.TAILLE_MAX + " pixels.");
        }
        RestaurantTableResponse table = tableService.generateQRCode(id); // garantit une adresse à jour
        byte[] png = qrCodeService.genererPng(table.qrCodeUrl(), size);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"table-" + table.number() + "-qr.png\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(png);
    }
}

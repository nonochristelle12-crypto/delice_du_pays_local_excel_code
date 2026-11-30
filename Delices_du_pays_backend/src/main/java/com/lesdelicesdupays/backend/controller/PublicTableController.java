package com.lesdelicesdupays.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.response.RestaurantTableResponse;
import com.lesdelicesdupays.backend.service.interfaces.TableService;

/**
 * API publique en lecture seule des tables du restaurant (DDP-52).
 * <p>
 * Permet au client (sans compte) et à la brigade d'obtenir le {@code tableId} d'une table :
 * soit en listant les tables actives, soit en résolvant un numéro lu dans l'URL du QR code
 * ({@code .../t/{numéro}}). La gestion (création, modification, suppression, QR) reste réservée
 * à l'admin par {@link TableController}.
 * <p>
 * Ces routes sont publiques : {@code /api/public/**} est autorisé sans jeton dans
 * {@code SecurityConfig}.
 */
@RestController
@RequestMapping("/api/public/tables")
public class PublicTableController {

    private final TableService tableService; // injecté par constructeur : dépendances explicites, testable

    public PublicTableController(TableService tableService) {
        this.tableService = tableService;
    }

    /**
     * Liste les tables actives, triées par numéro.
     * GET /api/public/tables
     * Réponses : 200 liste (éventuellement vide).
     */
    @GetMapping
    public ResponseEntity<List<RestaurantTableResponse>> listTables() {
        return ResponseEntity.ok(tableService.listTables(true));
    }

    /**
     * Résout une table à partir de son numéro (lu dans le QR code {@code /t/{numéro}}).
     * GET /api/public/tables/by-number/{number}
     * Réponses : 200 table | 400 numéro invalide | 404 table inconnue.
     */
    @GetMapping("/by-number/{number}")
    public ResponseEntity<RestaurantTableResponse> getTableByNumber(@PathVariable("number") int number) {
        return ResponseEntity.ok(tableService.getTableByNumber(number));
    }
}

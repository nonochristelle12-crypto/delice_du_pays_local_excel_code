package com.lesdelicesdupays.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.request.AccompanimentRequest;
import com.lesdelicesdupays.backend.dto.request.AvailabilityRequest;
import com.lesdelicesdupays.backend.dto.request.SetAccompanimentsRequest;
import com.lesdelicesdupays.backend.dto.response.AccompanimentResponse;
import com.lesdelicesdupays.backend.dto.response.CategoryResponse;
import com.lesdelicesdupays.backend.dto.response.DishResponse;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.service.interfaces.MenuService;

import jakarta.validation.Valid;

/**
 * API du menu côté personnel (DDP-65) : brigade (SERVER, COOK) et gérant (ADMIN)
 * lisent le catalogue complet, y compris les plats indisponibles et non publiés.
 * <p>
 * Le rôle est lu depuis le jeton JWT du personnel quand la sécurité est active
 * ({@code app.security.enabled=true}). Tant qu'elle est désactivée (développement),
 * le rôle est fourni via l'en-tête {@code X-Staff-Role: SERVER|COOK|ADMIN}.
 */
@RestController
@RequestMapping("/api/staff/menu")
public class StaffMenuController {

    private final MenuService menuService; // injecté par constructeur : dépendances explicites, testable

    public StaffMenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    /**
     * Catalogue complet des catégories : publiées ou non, jamais les archivées.
     * GET /api/staff/menu/categories
     * Réponses : 200 catégories | 401 rôle absent (mode dev) | 400 rôle mal formé
     */
    @GetMapping("/categories")
    public List<CategoryResponse> listCategories(@AuthenticationPrincipal StaffPrincipal principal,
                                                 @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader) {
        resolveRole(principal, staffRoleHeader);
        return menuService.listCategories();
    }

    /**
     * Catalogue complet des plats : indisponibles et non publiés inclus, jamais les archivés.
     * Le paramètre {@code categoryId} est optionnel : absent, toute la carte est renvoyée.
     * GET /api/staff/menu/dishes?categoryId=xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
     * Réponses : 200 plats | 401 rôle absent (mode dev) | 400 rôle ou categoryId mal formé
     */
    @GetMapping("/dishes")
    public List<DishResponse> listDishes(@RequestParam(required = false) UUID categoryId,
                                         @AuthenticationPrincipal StaffPrincipal principal,
                                         @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader) {
        resolveRole(principal, staffRoleHeader);
        return menuService.listDishes(categoryId);
    }

    /**
     * Bascule la disponibilité d'un plat (DDP-66) : rupture ou remise en service immédiate.
     * Réservé au cuisinier (COOK) et au gérant (ADMIN).
     * PATCH /api/staff/menu/dishes/{id}/availability
     * Corps : {"available": true|false}
     * Réponses : 200 plat mis à jour | 400 available manquant ou rôle mal formé | 401 rôle absent (mode dev)
     * | 403 serveur ou rôle non autorisé | 404 plat inconnu ou archivé
     */
    @PatchMapping("/dishes/{id}/availability")
    public DishResponse updateAvailability(@PathVariable("id") UUID id,
                                           @AuthenticationPrincipal StaffPrincipal principal,
                                           @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
                                           @Valid @RequestBody AvailabilityRequest request) {
        resolveMenuManager(principal, staffRoleHeader);
        return Boolean.TRUE.equals(request.available())
                ? menuService.markDishAvailable(id)
                : menuService.markDishUnavailable(id);
    }

    // ---------- Accompagnements partagés (DDP-67) : gestion directe par le cuisinier, sans proposition ----------

    /**
     * Catalogue des accompagnements non archivés (lecture par toute la brigade).
     * GET /api/staff/menu/accompaniments
     */
    @GetMapping("/accompaniments")
    public List<AccompanimentResponse> listAccompaniments(@AuthenticationPrincipal StaffPrincipal principal,
                                                          @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader) {
        resolveRole(principal, staffRoleHeader);
        return menuService.listAccompaniments();
    }

    /**
     * Crée un accompagnement partagé (prix unique, réutilisable par plusieurs plats). Réservé au cuisinier et au gérant.
     * POST /api/staff/menu/accompaniments
     * Réponses : 201 créé | 400 corps invalide | 401 rôle absent | 403 serveur | 409 nom déjà utilisé
     */
    @PostMapping("/accompaniments")
    @ResponseStatus(HttpStatus.CREATED)
    public AccompanimentResponse createAccompaniment(@AuthenticationPrincipal StaffPrincipal principal,
                                                     @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
                                                     @Valid @RequestBody AccompanimentRequest request) {
        resolveMenuManager(principal, staffRoleHeader);
        return menuService.createAccompaniment(request);
    }

    /**
     * Modifie un accompagnement, y compris son prix (sans validation de l'admin). Réservé au cuisinier et au gérant.
     * PATCH /api/staff/menu/accompaniments/{id}
     * Réponses : 200 mis à jour | 400 corps invalide | 401 rôle absent | 403 serveur | 404 inconnu ou archivé
     * | 409 nom déjà utilisé
     */
    @PatchMapping("/accompaniments/{id}")
    public AccompanimentResponse updateAccompaniment(@PathVariable("id") UUID id,
                                                     @AuthenticationPrincipal StaffPrincipal principal,
                                                     @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
                                                     @Valid @RequestBody AccompanimentRequest request) {
        resolveMenuManager(principal, staffRoleHeader);
        return menuService.updateAccompaniment(id, request);
    }

    /**
     * Retire un accompagnement (archivage). Réservé au cuisinier et au gérant.
     * DELETE /api/staff/menu/accompaniments/{id}
     * Réponses : 204 supprimé | 401 rôle absent | 403 serveur | 404 inconnu ou archivé
     */
    @DeleteMapping("/accompaniments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccompaniment(@PathVariable("id") UUID id,
                                    @AuthenticationPrincipal StaffPrincipal principal,
                                    @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader) {
        resolveMenuManager(principal, staffRoleHeader);
        menuService.deleteAccompaniment(id);
    }

    /**
     * Remplace la liste des accompagnements associés à un plat. Réservé au cuisinier et au gérant.
     * PUT /api/staff/menu/dishes/{id}/accompaniments
     * Corps : {"accompanimentIds": [...]}
     * Réponses : 200 plat mis à jour | 400 corps invalide | 401 rôle absent | 403 serveur | 404 plat ou accompagnement inconnu
     */
    @PutMapping("/dishes/{id}/accompaniments")
    public DishResponse setDishAccompaniments(@PathVariable("id") UUID id,
                                              @AuthenticationPrincipal StaffPrincipal principal,
                                              @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
                                              @Valid @RequestBody SetAccompanimentsRequest request) {
        resolveMenuManager(principal, staffRoleHeader);
        return menuService.setDishAccompaniments(id, request.accompanimentIds());
    }

    // Rôle depuis le JWT du personnel si présent ; sinon, repli de développement sur l'en-tête X-Staff-Role.
    // Contrairement au KDS, l'admin est autorisé : la brigade et le gérant lisent le catalogue complet.
    private Role resolveRole(StaffPrincipal principal, String staffRoleHeader) {
        if (principal != null) { // sécurité activée : source de vérité = jeton vérifié
            return principal.getRole();
        }
        if (staffRoleHeader == null || staffRoleHeader.isBlank()) {
            throw new ApiException(ErrorCode.UNAUTHORIZED,
                    "Rôle du personnel manquant (en-tête X-Staff-Role: SERVER, COOK ou ADMIN en développement).");
        }
        try {
            return Role.valueOf(staffRoleHeader.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ApiException(ErrorCode.INVALID_PARAMETER, "Rôle inconnu : utilisez SERVER, COOK ou ADMIN.");
        }
    }

    // Rupture et réactivation d'un plat : seuls le cuisinier et le gérant y ont droit (pas le serveur).
    private Role resolveMenuManager(StaffPrincipal principal, String staffRoleHeader) {
        Role role = resolveRole(principal, staffRoleHeader);
        if (role == Role.SERVER) {
            throw new ApiException(ErrorCode.FORBIDDEN,
                    "Seuls le cuisinier et le gérant changent la disponibilité d'un plat.");
        }
        return role;
    }
}

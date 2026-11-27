package com.lesdelicesdupays.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.lesdelicesdupays.backend.dto.request.MenuProposalRequest;
import com.lesdelicesdupays.backend.dto.request.ReviewProposalRequest;
import com.lesdelicesdupays.backend.dto.response.MenuProposalResponse;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.ResourceNotFoundException;
import com.lesdelicesdupays.backend.security.AdminRoleResolver;
import com.lesdelicesdupays.backend.security.StaffIdResolver;
import com.lesdelicesdupays.backend.security.StaffPrincipal;
import com.lesdelicesdupays.backend.security.StaffRoleResolver;
import com.lesdelicesdupays.backend.service.interfaces.MenuProposalService;

import jakarta.validation.Valid;

/**
 * API des propositions de modification du menu : le cuisinier propose, l'admin valide ou rejette.
 * <p>
 * Cuisinier : rôle dans le jeton JWT, ou {@code X-Staff-Role: COOK} en développement, et
 * {@code X-Staff-Id: <uuid>} pour tracer l'auteur.
 * Admin : {@code X-Staff-Role: ADMIN} et {@code X-Staff-Id: <uuid>} en développement.
 */
@Validated
@RestController
public class MenuProposalController {

    private final MenuProposalService proposalService;

    public MenuProposalController(MenuProposalService proposalService) {
        this.proposalService = proposalService;
    }

    // ---------- Cuisinier ----------

    /**
     * Soumet une proposition (statut PENDING).
     * Réponses : 200 proposition créée | 400 corps invalide | 401 rôle cuisinier absent | 403 rôle insuffisant
     */
    @PostMapping("/api/staff/menu-proposals")
    public MenuProposalResponse submit(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @RequestHeader(value = "X-Staff-Id", required = false) String staffIdHeader,
            @Valid @RequestBody MenuProposalRequest request) {
        UUID cookId = requireCook(principal, staffRoleHeader, staffIdHeader);
        return proposalService.submit(cookId, request);
    }

    /**
     * Propositions du cuisinier connecté, la plus récente d'abord.
     * Réponses : 200 liste | 401 rôle cuisinier absent | 403 rôle insuffisant
     */
    @GetMapping("/api/staff/menu-proposals")
    public List<MenuProposalResponse> listMine(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @RequestHeader(value = "X-Staff-Id", required = false) String staffIdHeader) {
        UUID cookId = requireCook(principal, staffRoleHeader, staffIdHeader);
        return proposalService.listByCook(cookId);
    }

    /**
     * Détail d'une proposition du cuisinier connecté (les autres sont invisibles : 404).
     * Réponses : 200 proposition | 401 rôle cuisinier absent | 403 rôle insuffisant | 404 proposition inconnue ou appartenant à un autre cuisinier
     */
    @GetMapping("/api/staff/menu-proposals/{id}")
    public MenuProposalResponse getMine(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @RequestHeader(value = "X-Staff-Id", required = false) String staffIdHeader,
            @PathVariable("id") UUID proposalId) {
        UUID cookId = requireCook(principal, staffRoleHeader, staffIdHeader);
        MenuProposalResponse proposal = proposalService.getProposal(proposalId);
        if (!cookId.equals(proposal.proposedBy())) {
            // On masque l'existence d'une proposition d'un autre cuisinier
            throw new ResourceNotFoundException("Proposition de menu", proposalId);
        }
        return proposal;
    }

    // ---------- Admin ----------

    /**
     * File des propositions en attente, la plus ancienne d'abord.
     * Réponses : 200 liste | 401 rôle admin absent | 403 rôle insuffisant
     */
    @GetMapping("/api/admin/menu-proposals")
    public List<MenuProposalResponse> listPending(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        return proposalService.listPending();
    }

    /**
     * Détail d'une proposition (admin).
     * Réponses : 200 proposition | 401 rôle admin absent | 403 rôle insuffisant | 404 proposition inconnue
     */
    @GetMapping("/api/admin/menu-proposals/{id}")
    public MenuProposalResponse getProposal(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @PathVariable("id") UUID proposalId) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        return proposalService.getProposal(proposalId);
    }

    /**
     * Approuve (applique au menu) ou rejette (motif obligatoire) une proposition.
     * Réponses : 200 décision appliquée | 400 décision ou motif manquant | 401 rôle admin absent | 403 rôle insuffisant | 404 proposition inconnue | 409 proposition déjà traitée
     */
    @PostMapping("/api/admin/menu-proposals/{id}/review")
    public MenuProposalResponse review(
            @AuthenticationPrincipal StaffPrincipal principal,
            @RequestHeader(value = "X-Staff-Role", required = false) String staffRoleHeader,
            @RequestHeader(value = "X-Staff-Id", required = false) String staffIdHeader,
            @PathVariable("id") UUID proposalId,
            @Valid @RequestBody ReviewProposalRequest request) {
        AdminRoleResolver.requireAdmin(principal, staffRoleHeader);
        UUID adminId = StaffIdResolver.resolve(principal, staffIdHeader);
        return proposalService.review(proposalId, adminId, request);
    }

    private UUID requireCook(StaffPrincipal principal, String staffRoleHeader, String staffIdHeader) {
        Role role = StaffRoleResolver.resolve(principal, staffRoleHeader);
        if (role != Role.COOK) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Seul un cuisinier peut proposer une modification du menu.");
        }
        return StaffIdResolver.resolve(principal, staffIdHeader);
    }
}

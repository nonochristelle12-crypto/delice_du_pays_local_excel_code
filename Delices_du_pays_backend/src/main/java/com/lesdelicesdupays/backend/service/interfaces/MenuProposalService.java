package com.lesdelicesdupays.backend.service.interfaces;

import java.util.List;
import java.util.UUID;

import com.lesdelicesdupays.backend.dto.request.MenuProposalRequest;
import com.lesdelicesdupays.backend.dto.request.ReviewProposalRequest;
import com.lesdelicesdupays.backend.dto.response.MenuProposalResponse;

/**
 * Contrat des propositions de modification du menu : le cuisinier propose, l'admin valide ou rejette.
 * Politique : une proposition n'est jamais supprimée (trace de qui a proposé et décidé quoi).
 */
public interface MenuProposalService {

    /**
     * Soumet une proposition (statut PENDING) et notifie l'admin (MENU_PROPOSED).
     * Le contenu (payload) est validé selon le type d'élément avec les mêmes règles que les requêtes du menu.
     * Erreurs : VALIDATION_ERROR (contenu invalide), RESOURCE_NOT_FOUND (cible inconnue ou archivée pour UPDATE / DELETE).
     * @param cookId cuisinier auteur (issu du jeton)
     */
    MenuProposalResponse submit(UUID cookId, MenuProposalRequest request);

    /**
     * Propositions en attente, la plus ancienne d'abord (file de l'admin).
     */
    List<MenuProposalResponse> listPending();

    /**
     * Propositions d'un cuisinier, la plus récente d'abord (suivi par le cuisinier).
     */
    List<MenuProposalResponse> listByCook(UUID cookId);

    /**
     * Renvoie une proposition. Erreur : RESOURCE_NOT_FOUND (pour un cuisinier, seulement si c'est la sienne).
     */
    MenuProposalResponse getProposal(UUID proposalId);

    /**
     * Approuve (applique la modification au menu via MenuService, statut PUBLISHED) ou rejette (statut REJECTED, motif obligatoire).
     * Notifie le cuisinier (MENU_REVIEWED) et, si approuvée, serveurs et cuisiniers (MENU_UPDATED).
     * Erreurs : REASON_REQUIRED (rejet sans motif), BUSINESS_RULE_VIOLATION (proposition déjà traitée).
     * @param adminId admin qui décide (issu du jeton)
     */
    MenuProposalResponse review(UUID proposalId, UUID adminId, ReviewProposalRequest request);
}
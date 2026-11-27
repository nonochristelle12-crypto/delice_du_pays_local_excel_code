package com.lesdelicesdupays.backend.mapper;

import java.util.Collections;
import java.util.List;

import com.lesdelicesdupays.backend.dto.response.MenuProposalResponse;
import com.lesdelicesdupays.backend.model.MenuProposal;

/**
 * Mapper statique pour convertir MenuProposal (entité MongoDB) en MenuProposalResponse (DTO API).
 */
public final class MenuProposalMapper {

    private MenuProposalMapper() {
        // Classe utilitaire : pas d'instanciation
    }

    /**
     * Convertit une MenuProposal en MenuProposalResponse.
     * @param proposal Entité source (peut être null)
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static MenuProposalResponse toResponse(MenuProposal proposal) {
        if (proposal == null) {
            return null;
        }
        return new MenuProposalResponse(
                proposal.getId(),
                proposal.getAction(),
                proposal.getEntityType(),
                proposal.getTargetId(),
                proposal.getPayload(),
                proposal.getStatus(),
                proposal.getRejectionReason(),
                proposal.getProposedBy(),
                proposal.getReviewedBy(),
                proposal.getSubmittedAt(),
                proposal.getReviewedAt()
        );
    }

    /**
     * Convertit une liste de MenuProposal en liste de MenuProposalResponse.
     * @param proposals Liste d'entités source
     * @return Liste de DTO de réponse (même ordre)
     */
    public static List<MenuProposalResponse> toResponseList(List<MenuProposal> proposals) {
        if (proposals == null) {
            return Collections.emptyList();
        }
        return proposals.stream()
                .map(MenuProposalMapper::toResponse)
                .toList();
    }
}
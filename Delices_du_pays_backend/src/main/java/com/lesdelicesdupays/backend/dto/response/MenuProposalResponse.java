package com.lesdelicesdupays.backend.dto.response;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import com.lesdelicesdupays.backend.enums.MenuEntityType;
import com.lesdelicesdupays.backend.enums.ProposalAction;
import com.lesdelicesdupays.backend.enums.ProposalStatus;

/**
 * DTO de réponse pour une proposition de modification du menu.
 */
public record MenuProposalResponse(
        UUID id,                        // Identifiant unique de la proposition
        ProposalAction action,          // CREATE, UPDATE ou DELETE
        MenuEntityType entityType,      // DISH, OPTION ou CATEGORY
        UUID targetId,                  // Élément visé (null pour une création)
        Map<String, Object> payload,    // Contenu proposé
        ProposalStatus status,          // PENDING, PUBLISHED ou REJECTED
        String rejectionReason,         // Motif du rejet (null sinon)
        UUID proposedBy,                // Cuisinier auteur de la proposition
        UUID reviewedBy,                // Admin qui a décidé (null tant qu'en attente)
        Instant submittedAt,            // Date de soumission
        Instant reviewedAt              // Date de la décision (null tant qu'en attente)
) {
}
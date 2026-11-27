package com.lesdelicesdupays.backend.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.lesdelicesdupays.backend.enums.ProposalStatus;
import com.lesdelicesdupays.backend.model.MenuProposal;

/**
 * Repository Spring Data MongoDB pour l'entité MenuProposal (collection "menu_proposals").
 */
public interface MenuProposalRepository extends MongoRepository<MenuProposal, UUID> {

    // File de l'admin : les propositions d'un état donné (ex : PENDING), la plus ancienne d'abord
    List<MenuProposal> findByStatusOrderBySubmittedAtAsc(ProposalStatus status);

    // Suivi du cuisinier : toutes ses propositions, la plus récente d'abord
    List<MenuProposal> findByProposedByOrderBySubmittedAtDesc(UUID proposedBy);
}
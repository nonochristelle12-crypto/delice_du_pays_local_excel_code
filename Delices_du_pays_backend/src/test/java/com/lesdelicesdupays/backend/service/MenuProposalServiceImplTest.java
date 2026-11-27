package com.lesdelicesdupays.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.lesdelicesdupays.backend.dto.request.MenuProposalRequest;
import com.lesdelicesdupays.backend.dto.request.ReviewProposalRequest;
import com.lesdelicesdupays.backend.dto.response.MenuProposalResponse;
import com.lesdelicesdupays.backend.enums.MenuEntityType;
import com.lesdelicesdupays.backend.enums.ProposalAction;
import com.lesdelicesdupays.backend.enums.ProposalStatus;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.BusinessRuleException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.model.MenuProposal;
import com.lesdelicesdupays.backend.repository.MenuProposalRepository;
import com.lesdelicesdupays.backend.service.implementation.MenuProposalServiceImpl;
import com.lesdelicesdupays.backend.service.interfaces.MenuService;
import com.lesdelicesdupays.backend.service.interfaces.NotificationService;

/**
 * Tests unitaires des propositions de modification du menu, sans MongoDB.
 */
class MenuProposalServiceImplTest {

    private MenuProposalRepository proposalRepository;
    private MenuService menuService;
    private NotificationService notificationService;
    private MenuProposalServiceImpl service;

    private final UUID cookId = UUID.randomUUID();
    private final UUID adminId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        proposalRepository = mock(MenuProposalRepository.class);
        menuService = mock(MenuService.class);
        notificationService = mock(NotificationService.class);
        service = new MenuProposalServiceImpl(proposalRepository, menuService, notificationService);
    }

    @Test
    @DisplayName("Une création sans contenu est refusée")
    void creationSansContenuRefusee() {
        MenuProposalRequest request = new MenuProposalRequest(ProposalAction.CREATE, MenuEntityType.DISH, null, null);

        ApiException ex = assertThrows(ApiException.class, () -> service.submit(cookId, request));
        assertEquals(ErrorCode.INVALID_PARAMETER, ex.getErrorCode());
        verify(proposalRepository, never()).save(any());
    }

    @Test
    @DisplayName("Une modification sans cible est refusée")
    void modificationSansCibleRefusee() {
        MenuProposalRequest request = new MenuProposalRequest(ProposalAction.UPDATE, MenuEntityType.DISH, null,
                Map.of("name", "Nouveau nom"));

        ApiException ex = assertThrows(ApiException.class, () -> service.submit(cookId, request));
        assertEquals(ErrorCode.INVALID_PARAMETER, ex.getErrorCode());
    }

    @Test
    @DisplayName("Une proposition valide est enregistrée en attente")
    void propositionValideEnregistree() {
        MenuProposalRequest request = new MenuProposalRequest(ProposalAction.CREATE, MenuEntityType.DISH, null,
                Map.of("name", "Nouveau plat", "price", 2500));
        when(proposalRepository.save(any(MenuProposal.class))).thenAnswer(inv -> inv.getArgument(0));

        MenuProposalResponse response = service.submit(cookId, request);

        assertEquals(ProposalStatus.PENDING, response.status());
        assertEquals(cookId, response.proposedBy());
        assertEquals(ProposalAction.CREATE, response.action());
    }

    @Test
    @DisplayName("Un rejet sans motif est refusé")
    void rejetSansMotifRefuse() {
        MenuProposal proposal = proposal();
        when(proposalRepository.findById(proposal.getId())).thenReturn(Optional.of(proposal));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.review(proposal.getId(), adminId, new ReviewProposalRequest(false, null)));
        assertEquals(ErrorCode.REASON_REQUIRED, ex.getErrorCode());
    }

    @Test
    @DisplayName("Une proposition déjà traitée ne peut pas être revue")
    void propositionDejaTraiteeRefusee() {
        MenuProposal proposal = proposal();
        proposal.setStatus(ProposalStatus.PUBLISHED);
        when(proposalRepository.findById(proposal.getId())).thenReturn(Optional.of(proposal));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.review(proposal.getId(), adminId, new ReviewProposalRequest(true, null)));
        assertEquals(ErrorCode.BUSINESS_RULE_VIOLATION, ex.getErrorCode());
    }

    @Test
    @DisplayName("Une approbation applique la modification au menu et publie la proposition")
    void approbationAppliqueLaModification() {
        MenuProposal proposal = proposal();
        when(proposalRepository.findById(proposal.getId())).thenReturn(Optional.of(proposal));
        when(proposalRepository.save(any(MenuProposal.class))).thenAnswer(inv -> inv.getArgument(0));

        MenuProposalResponse response = service.review(proposal.getId(), adminId,
                new ReviewProposalRequest(true, null));

        assertEquals(ProposalStatus.PUBLISHED, response.status());
        assertEquals(adminId, response.reviewedBy());
        verify(menuService).createDish(any());
    }

    @Test
    @DisplayName("Un rejet motivé passe la proposition en REJECTED")
    void rejetMotive() {
        MenuProposal proposal = proposal();
        when(proposalRepository.findById(proposal.getId())).thenReturn(Optional.of(proposal));
        when(proposalRepository.save(any(MenuProposal.class))).thenAnswer(inv -> inv.getArgument(0));

        MenuProposalResponse response = service.review(proposal.getId(), adminId,
                new ReviewProposalRequest(false, "Prix incohérent avec la carte."));

        assertEquals(ProposalStatus.REJECTED, response.status());
        assertEquals("Prix incohérent avec la carte.", response.rejectionReason());
        verify(menuService, never()).createDish(any());
    }

    private MenuProposal proposal() {
        MenuProposal proposal = new MenuProposal(ProposalAction.CREATE, MenuEntityType.DISH, null,
                Map.of("name", "Nouveau plat", "price", 2500), cookId);
        proposal.setId(UUID.randomUUID());
        return proposal;
    }
}

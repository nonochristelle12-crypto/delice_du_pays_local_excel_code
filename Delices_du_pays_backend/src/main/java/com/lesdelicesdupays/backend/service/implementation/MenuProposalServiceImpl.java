package com.lesdelicesdupays.backend.service.implementation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.math.BigDecimal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.lesdelicesdupays.backend.dto.request.MenuProposalRequest;
import com.lesdelicesdupays.backend.dto.request.ReviewProposalRequest;
import com.lesdelicesdupays.backend.dto.response.MenuProposalResponse;
import com.lesdelicesdupays.backend.enums.MenuEntityType;
import com.lesdelicesdupays.backend.enums.NotificationType;
import com.lesdelicesdupays.backend.enums.ProposalAction;
import com.lesdelicesdupays.backend.enums.ProposalStatus;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.BusinessRuleException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.ResourceNotFoundException;
import com.lesdelicesdupays.backend.mapper.MenuProposalMapper;
import com.lesdelicesdupays.backend.model.MenuProposal;
import com.lesdelicesdupays.backend.repository.MenuProposalRepository;
import com.lesdelicesdupays.backend.service.interfaces.MenuProposalService;
import com.lesdelicesdupays.backend.service.interfaces.MenuService;
import com.lesdelicesdupays.backend.service.interfaces.NotificationService;

/**
 * Propositions de modification du menu : le cuisinier propose, l'admin valide ou rejette.
 * Une proposition n'est jamais supprimée (trace de qui a proposé et décidé quoi).
 */
@Service
public class MenuProposalServiceImpl implements MenuProposalService {

    private static final Logger log = LoggerFactory.getLogger(MenuProposalServiceImpl.class);

    private final MenuProposalRepository proposalRepository;
    private final MenuService menuService;
    private final NotificationService notificationService;

    public MenuProposalServiceImpl(MenuProposalRepository proposalRepository,
                                   MenuService menuService,
                                   NotificationService notificationService) {
        this.proposalRepository = proposalRepository;
        this.menuService = menuService;
        this.notificationService = notificationService;
    }

    @Override
    public MenuProposalResponse submit(UUID cookId, MenuProposalRequest request) {
        ProposalAction action = request.action();
        MenuEntityType entityType = request.entityType();
        UUID targetId = request.targetId();
        Map<String, Object> payload = request.payload();

        // Règles de validation selon l'action (pas de contenu applicatif dans le payload ici ;
        // la validation stricte est faite par l'admin au moment du review, ou par MenuService à l'approbation)
        switch (action) {
            case CREATE -> {
                if (targetId != null) {
                    throw new ApiException(ErrorCode.INVALID_PARAMETER,
                            "Une création ne doit pas cibler un élément existant (targetId doit être null).");
                }
                if (payload == null || payload.isEmpty()) {
                    throw new ApiException(ErrorCode.INVALID_PARAMETER,
                            "Le contenu proposé est obligatoire pour une création.");
                }
            }
            case UPDATE -> {
                if (targetId == null) {
                    throw new ApiException(ErrorCode.INVALID_PARAMETER,
                            "La modification doit cibler un élément existant (targetId obligatoire).");
                }
                if (payload == null || payload.isEmpty()) {
                    throw new ApiException(ErrorCode.INVALID_PARAMETER,
                            "Le contenu proposé est obligatoire pour une modification.");
                }
            }
            case DELETE -> {
                if (targetId == null) {
                    throw new ApiException(ErrorCode.INVALID_PARAMETER,
                            "La suppression doit cibler un élément existant (targetId obligatoire).");
                }
            }
        }

        MenuProposal proposal = new MenuProposal(action, entityType, targetId, payload, cookId);
        MenuProposal saved = proposalRepository.save(proposal);

        // Notifie l'admin qu'une nouvelle proposition l'attend
        try {
            notificationService.notifyRoles(List.of(com.lesdelicesdupays.backend.enums.Role.ADMIN),
                    NotificationType.MENU_PROPOSED,
                    "Nouvelle proposition de modification du menu : " + action + " " + entityType);
        } catch (RuntimeException e) {
            log.warn("Échec de la notification de proposition de menu", e);
        }

        return MenuProposalMapper.toResponse(saved);
    }

    @Override
    public List<MenuProposalResponse> listPending() {
        return MenuProposalMapper.toResponseList(proposalRepository.findByStatusOrderBySubmittedAtAsc(ProposalStatus.PENDING));
    }

    @Override
    public List<MenuProposalResponse> listByCook(UUID cookId) {
        return MenuProposalMapper.toResponseList(proposalRepository.findByProposedByOrderBySubmittedAtDesc(cookId));
    }

    @Override
    public MenuProposalResponse getProposal(UUID proposalId) {
        MenuProposal proposal = proposalRepository.findById(proposalId)
                .orElseThrow(() -> new ResourceNotFoundException("Proposition de menu", proposalId));
        return MenuProposalMapper.toResponse(proposal);
    }

    @Override
    public MenuProposalResponse review(UUID proposalId, UUID adminId, ReviewProposalRequest request) {
        MenuProposal proposal = proposalRepository.findById(proposalId)
                .orElseThrow(() -> new ResourceNotFoundException("Proposition de menu", proposalId));
        if (proposal.getStatus() != ProposalStatus.PENDING) {
            throw new BusinessRuleException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Cette proposition a déjà été traitée (statut : " + proposal.getStatus() + ").");
        }

        boolean approved = request.approved() != null && request.approved();
        String reason = request.reason() == null ? null : request.reason().trim();

        if (!approved && (reason == null || reason.isBlank())) {
            throw new ApiException(ErrorCode.REASON_REQUIRED,
                    "Un motif est obligatoire pour rejeter une proposition.");
        }

        // Applique la modification au menu AVANT de marquer la proposition publiée :
        // si l'application échoue, la proposition reste PENDING et peut être corrigée/retraitée.
        if (approved) {
            applyApprovedProposal(proposal);
        }

        proposal.setStatus(approved ? ProposalStatus.PUBLISHED : ProposalStatus.REJECTED);
        proposal.setReviewedBy(adminId);
        proposal.setReviewedAt(java.time.Instant.now());
        if (!approved) {
            proposal.setRejectionReason(reason);
        }
        MenuProposal saved = proposalRepository.save(proposal);

        if (approved) {
            // Tous les membres de la salle sont informés que le menu a changé
            try {
                notificationService.notifyRoles(List.of(Role.SERVER, Role.COOK),
                        NotificationType.MENU_UPDATED,
                        "Une proposition de modification du menu a été approuvée et appliquée.");
            } catch (RuntimeException e) {
                log.warn("Échec de la notification de mise à jour du menu", e);
            }
        }

        // Notifie le cuisinier de la décision
        try {
            notificationService.notifyUser(saved.getProposedBy(), NotificationType.MENU_REVIEWED,
                    "Votre proposition de modification du menu (" + proposal.getAction() + " " + proposal.getEntityType()
                            + ") a été " + (approved ? "approuvée" : "rejetée") + "." + (reason != null ? " Motif : " + reason : ""));
        } catch (RuntimeException e) {
            log.warn("Échec de la notification de décision de proposition", e);
        }

        return MenuProposalMapper.toResponse(saved);
    }

    /**
     * Applique au menu les changements d'une proposition approuvée.
     * 
     * @throws RuntimeException si la cible à modifier ou supprimer est introuvable
     */
    private void applyApprovedProposal(MenuProposal proposal) {
        ProposalAction action = proposal.getAction();
        MenuEntityType entityType = proposal.getEntityType();
        UUID targetId = proposal.getTargetId();
        Map<String, Object> payload = proposal.getPayload();

        switch (entityType) {
            case DISH -> {
                switch (action) {
                    case CREATE -> menuService.createDish(mapToDishRequest(payload));
                    case UPDATE -> menuService.updateDish(targetId, mapToDishRequest(payload));
                    case DELETE -> menuService.deleteDish(targetId);
                    default -> { /* ignore */ }
                }
            }
            case OPTION -> {
                switch (action) {
                    case CREATE -> menuService.createOption(mapToOptionRequest(payload));
                    case UPDATE -> menuService.updateOption(targetId, mapToOptionRequest(payload));
                    case DELETE -> menuService.deleteOption(targetId);
                    default -> { /* ignore */ }
                }
            }
            case CATEGORY -> {
                switch (action) {
                    case CREATE -> menuService.createCategory(mapToCategoryRequest(payload));
                    case UPDATE -> menuService.updateCategory(targetId, mapToCategoryRequest(payload));
                    case DELETE -> menuService.deleteCategory(targetId);
                    default -> { /* ignore */ }
                }
            }
        }
    }

    // ---------- Mappage du payload vers les requêtes du menu ----------

    private com.lesdelicesdupays.backend.dto.request.DishRequest mapToDishRequest(Map<String, Object> payload) {
        return new com.lesdelicesdupays.backend.dto.request.DishRequest(
                asString(payload, "name", ""),
                asString(payload, "description", null),
                asBigDecimal(payload, "price", null),
                asString(payload, "imageUrl", null),
                asList(payload, "allergens", null),
                asUUID(payload, "categoryId", null),
                asUUIDList(payload, "accompanimentIds", null), // DDP-67 : les propositions de plat portent les accompagnements
                asBoolean(payload, "available"),
                asBoolean(payload, "published")
        );
    }

    private com.lesdelicesdupays.backend.dto.request.DishOptionRequest mapToOptionRequest(Map<String, Object> payload) {
        return new com.lesdelicesdupays.backend.dto.request.DishOptionRequest(
                asUUID(payload, "dishId", null),
                asString(payload, "name", ""),
                asBigDecimal(payload, "extraPrice", null),
                asBoolean(payload, "published")
        );
    }

    private com.lesdelicesdupays.backend.dto.request.CategoryRequest mapToCategoryRequest(Map<String, Object> payload) {
        return new com.lesdelicesdupays.backend.dto.request.CategoryRequest(
                asString(payload, "name", ""),
                asInt(payload, "displayOrder", 0),
                asBoolean(payload, "published")
        );
    }

    @SuppressWarnings("unchecked")
    private String asString(Map<String, Object> map, String key, String defaultValue) {
        if (map == null) {
            return defaultValue;
        }
        Object value = map.get(key);
        return value != null ? value.toString() : defaultValue;
    }

    private BigDecimal asBigDecimal(Map<String, Object> map, String key, BigDecimal defaultValue) {
        if (map == null) {
            return defaultValue;
        }
        Object value = map.get(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> asList(Map<String, Object> map, String key, List<String> defaultValue) {
        if (map == null) {
            return defaultValue;
        }
        Object value = map.get(key);
        return value instanceof List ? (List<String>) value : defaultValue;
    }

    // Liste d'identifiants (accompagnements) : null si absente ou invalide
    private List<UUID> asUUIDList(Map<String, Object> map, String key, List<UUID> defaultValue) {
        if (map == null) {
            return defaultValue;
        }
        Object value = map.get(key);
        if (!(value instanceof List<?> raw)) {
            return defaultValue;
        }
        List<UUID> ids = new ArrayList<>();
        for (Object item : raw) {
            if (item == null) {
                continue;
            }
            try {
                ids.add(UUID.fromString(item.toString()));
            } catch (IllegalArgumentException e) {
                return defaultValue;
            }
        }
        return ids;
    }

    private UUID asUUID(Map<String, Object> map, String key, UUID defaultValue) {
        if (map == null) {
            return defaultValue;
        }
        Object value = map.get(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return UUID.fromString(value.toString());
        } catch (IllegalArgumentException e) {
            return defaultValue;
        }
    }

    private Integer asInt(Map<String, Object> map, String key, Integer defaultValue) {
        if (map == null) {
            return defaultValue;
        }
        Object value = map.get(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.valueOf(value.toString());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private Boolean asBoolean(Map<String, Object> map, String key) {
        if (map == null) {
            return null;
        }
        Object value = map.get(key);
        return value instanceof Boolean ? (Boolean) value : null;
    }
}
package com.lesdelicesdupays.backend.service.implementation;

import static com.lesdelicesdupays.backend.enums.OrderStatus.CANCELLED;
import static com.lesdelicesdupays.backend.enums.OrderStatus.COMPLETED;
import static com.lesdelicesdupays.backend.enums.OrderStatus.PENDING;
import static com.lesdelicesdupays.backend.enums.OrderStatus.PREPARING;
import static com.lesdelicesdupays.backend.enums.OrderStatus.REJECTED;
import static com.lesdelicesdupays.backend.enums.OrderStatus.SENT_TO_KITCHEN;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

import com.lesdelicesdupays.backend.dto.request.CancelItemRequest;
import com.lesdelicesdupays.backend.dto.request.ChangeStatusRequest;
import com.lesdelicesdupays.backend.dto.request.CreateOrderRequest;
import com.lesdelicesdupays.backend.dto.request.ModifyOrderRequest;
import com.lesdelicesdupays.backend.dto.request.OrderItemRequest;
import com.lesdelicesdupays.backend.dto.response.OrderResponse;
import com.lesdelicesdupays.backend.enums.NotificationType;
import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.BusinessRuleException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.InvalidOrderTransitionException;
import com.lesdelicesdupays.backend.exception.ResourceNotFoundException;
import com.lesdelicesdupays.backend.mapper.OrderMapper;
import com.lesdelicesdupays.backend.model.Accompaniment;
import com.lesdelicesdupays.backend.model.ClientSession;
import com.lesdelicesdupays.backend.model.Dish;
import com.lesdelicesdupays.backend.model.DishOption;
import com.lesdelicesdupays.backend.model.Order;
import com.lesdelicesdupays.backend.model.OrderItem;
import com.lesdelicesdupays.backend.model.RestaurantTable;
import com.lesdelicesdupays.backend.repository.ClientSessionRepository;
import com.lesdelicesdupays.backend.repository.AccompanimentRepository;
import com.lesdelicesdupays.backend.repository.DishOptionRepository;
import com.lesdelicesdupays.backend.repository.DishRepository;
import com.lesdelicesdupays.backend.repository.OrderRepository;
import com.lesdelicesdupays.backend.repository.RestaurantTableRepository;
import com.lesdelicesdupays.backend.service.KdsWebSocketService;
import com.lesdelicesdupays.backend.service.interfaces.NotificationService;
import com.lesdelicesdupays.backend.service.interfaces.OrderService;

/**
 * Règles de gestion des commandes : création, suivi, transitions de statut, modification, annulation.
 */
@Service
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    // Cycle de vie : pour chaque statut, les statuts suivants autorisés. COMPLETED et CANCELLED sont finaux.
    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = new EnumMap<>(OrderStatus.class);

    static {
        TRANSITIONS.put(PENDING, EnumSet.of(SENT_TO_KITCHEN, REJECTED, CANCELLED));
        TRANSITIONS.put(REJECTED, EnumSet.of(PENDING)); // après modification par le serveur
        TRANSITIONS.put(SENT_TO_KITCHEN, EnumSet.of(PREPARING, CANCELLED));
        TRANSITIONS.put(PREPARING, EnumSet.of(COMPLETED, CANCELLED));
        TRANSITIONS.put(COMPLETED, EnumSet.noneOf(OrderStatus.class));
        TRANSITIONS.put(CANCELLED, EnumSet.noneOf(OrderStatus.class));
    }

    // Statuts que chaque rôle a le droit de demander via changeStatus
    private static final Set<OrderStatus> SERVER_TARGETS = EnumSet.of(SENT_TO_KITCHEN, REJECTED);
    private static final Set<OrderStatus> COOK_TARGETS = EnumSet.of(PREPARING, COMPLETED, CANCELLED);
    // Le cuisinier ne voit pas les commandes PENDING ni REJECTED
    private static final Set<OrderStatus> COOK_VISIBLE = EnumSet.of(SENT_TO_KITCHEN, PREPARING, COMPLETED, CANCELLED);

    private final OrderRepository orderRepository;
    private final ClientSessionRepository sessionRepository;
    private final RestaurantTableRepository tableRepository;
    private final DishRepository dishRepository;
    private final DishOptionRepository dishOptionRepository;
    private final AccompanimentRepository accompanimentRepository;
    private final NotificationService notificationService;
    private final TaskScheduler taskScheduler;
    private final long serverDelaySeconds;
    private final KdsWebSocketService kdsWebSocketService;

    public OrderServiceImpl(OrderRepository orderRepository,
                            ClientSessionRepository sessionRepository,
                            RestaurantTableRepository tableRepository,
                            DishRepository dishRepository,
                            DishOptionRepository dishOptionRepository,
                            AccompanimentRepository accompanimentRepository,
                            NotificationService notificationService,
                            TaskScheduler taskScheduler,
                            @Value("${app.order.server-delay-seconds:0}") long serverDelaySeconds,
                            KdsWebSocketService kdsWebSocketService) {
        this.orderRepository = orderRepository;
        this.sessionRepository = sessionRepository;
        this.tableRepository = tableRepository;
        this.dishRepository = dishRepository;
        this.dishOptionRepository = dishOptionRepository;
        this.accompanimentRepository = accompanimentRepository;
        this.notificationService = notificationService;
        this.taskScheduler = taskScheduler;
        this.serverDelaySeconds = serverDelaySeconds;
        this.kdsWebSocketService = kdsWebSocketService;
    }

    /** Une transition est-elle autorisée ? Publique pour pouvoir être testée directement. */
    public static boolean isTransitionAllowed(OrderStatus from, OrderStatus to) {
        return TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }

    // ---------- Client ----------

    @Override
    public OrderResponse placeOrder(UUID sessionId, CreateOrderRequest request) {
        ClientSession session = sessionRepository.findById(sessionId)
                .filter(s -> s.getStatus() == SessionStatus.ACTIVE)
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED, "Session invalide ou expirée."));

        // Idempotence offline : si la PWA rejoue une commande déjà reçue (réponse perdue, reconnexion),
        // on renvoie la commande existante au lieu d'en créer une seconde.
        String clientRequestId = cleanText(request.clientRequestId());
        if (clientRequestId != null) {
            Optional<Order> alreadyCreated = orderRepository.findBySessionIdAndClientRequestId(sessionId, clientRequestId);
            if (alreadyCreated.isPresent()) {
                Order existing = alreadyCreated.get();
                return OrderMapper.toClientResponse(existing, displayedStatus(existing));
            }
        }

        RestaurantTable table = tableRepository.findById(session.getTableId())
                .orElseThrow(() -> new ResourceNotFoundException("Table", session.getTableId()));
        if (!table.isActive()) {
            throw new BusinessRuleException(ErrorCode.TABLE_INACTIVE, "Cette table n'est pas disponible.");
        }

        List<OrderItem> items = buildItems(request.items()); // prix lus dans le menu
        Order order = new Order(); // statut PENDING et date de création par défaut
        order.setTableId(table.getId()); // la table vient de la session, jamais du client
        order.setTableNumber(table.getNumber()); // numéro recopié : le ticket KDS l'affiche sans requête supplémentaire
        order.setSessionId(sessionId);
        order.setClientRequestId(clientRequestId);
        order.setNotes(cleanText(request.notes()));
        order.setItems(items);
        order.setTotal(computeTotal(items));

        final Order saved;
        try {
            saved = orderRepository.save(order);
        } catch (DuplicateKeyException e) {
            // Deux retries strictement simultanés : l'index unique a départagé, on relit la commande gagnante.
            if (clientRequestId == null) {
                throw e;
            }
            Order existing = orderRepository.findBySessionIdAndClientRequestId(sessionId, clientRequestId)
                    .orElseThrow(() -> e);
            return OrderMapper.toClientResponse(existing, displayedStatus(existing));
        }

        scheduleServerNotification(saved);
        return OrderMapper.toClientResponse(saved, displayedStatus(saved));
    }

    @Override
    public List<OrderResponse> listClientOrders(UUID sessionId) {
        return orderRepository.findBySessionIdOrderByCreatedAtAsc(sessionId).stream()
                .map(order -> OrderMapper.toClientResponse(order, displayedStatus(order)))
                .toList();
    }

    @Override
    public OrderResponse getClientOrder(UUID sessionId, UUID orderId) {
        Order order = findClientOrder(sessionId, orderId);
        return OrderMapper.toClientResponse(order, displayedStatus(order));
    }

    @Override
    public OrderResponse cancelByClient(UUID sessionId, UUID orderId) {
        Order order = findClientOrder(sessionId, orderId);
        if (order.getStatus() != PENDING) {
            // Message volontairement générique : le client ne doit pas apprendre les statuts internes
            throw new BusinessRuleException(ErrorCode.INVALID_ORDER_TRANSITION, "Cette commande ne peut plus être annulée.");
        }
        boolean alreadyVisibleToServer = isVisibleToServer(order);
        order.setStatus(CANCELLED);
        order.setCancellationReason("Annulée par le client.");
        Order saved = orderRepository.save(order);
        if (alreadyVisibleToServer) { // inutile de prévenir le serveur d'une commande qu'il n'a jamais vue
            safely(() -> notificationService.notifyRoles(List.of(Role.SERVER), NotificationType.ORDER_CANCELLED,
                    "La commande de la " + tableLabel(saved.getTableId()) + " a été annulée par le client."));
        }
        return OrderMapper.toClientResponse(saved, displayedStatus(saved));
    }

    // ---------- Serveur et cuisinier ----------

    @Override
    public List<OrderResponse> listOrders(OrderStatus status, Role actorRole) {
        requireStaffRole(actorRole);
        List<Order> orders;
        if (status != null) {
            orders = orderRepository.findByStatusOrderByCreatedAtAsc(status);
        } else if (actorRole == Role.COOK) {
            orders = orderRepository.findByStatusInOrderByCreatedAtAsc(COOK_VISIBLE);
        } else {
            orders = orderRepository.findAll(Sort.by(Sort.Direction.ASC, "createdAt")); // la plus ancienne d'abord
        }
        return OrderMapper.toResponseList(orders.stream()
                .filter(order -> isVisibleTo(order, actorRole)) // délai d'arrivée chez le serveur, statuts cachés au cuisinier
                .toList());
    }

    @Override
    public OrderResponse getOrder(UUID orderId, Role actorRole) {
        requireStaffRole(actorRole);
        Order order = findOrder(orderId);
        if (!isVisibleTo(order, actorRole)) {
            throw new ResourceNotFoundException("Commande", orderId); // invisible = introuvable
        }
        return OrderMapper.toResponse(order);
    }

    @Override
    public boolean verifyPresence(UUID orderId) {
        Order order = findOrder(orderId);
        return !sessionRepository.findByTableIdAndStatus(order.getTableId(), SessionStatus.ACTIVE).isEmpty();
    }

    @Override
    public OrderResponse changeStatus(UUID orderId, ChangeStatusRequest request, Role actorRole) {
        requireStaffRole(actorRole);
        OrderStatus target = request.status();
        Set<OrderStatus> allowedTargets = (actorRole == Role.SERVER) ? SERVER_TARGETS : COOK_TARGETS;
        if (!allowedTargets.contains(target)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Ce changement de statut n'est pas autorisé pour votre rôle.");
        }

        Order order = findOrder(orderId);
        if (!isVisibleTo(order, actorRole)) {
            throw new ResourceNotFoundException("Commande", orderId);
        }
        OrderStatus current = order.getStatus();
        if (!isTransitionAllowed(current, target)) {
            throw new InvalidOrderTransitionException(current, target);
        }

        String reason = cleanText(request.reason());
        if ((target == REJECTED || target == CANCELLED) && reason == null) {
            throw new BusinessRuleException(ErrorCode.REASON_REQUIRED, "Un motif est obligatoire pour cette action.");
        }

        order.setStatus(target);
        if (target == COMPLETED) {
            order.setCompletedAt(Instant.now()); // base du temps moyen de préparation (createdAt → completedAt)
        }
        if (target == REJECTED) {
            order.setRejectionReason(reason);
        } else if (target == CANCELLED) {
            order.setCancellationReason(reason);
        }
        Order saved = orderRepository.save(order);
        notifyAfterTransition(saved, target, reason);
        return OrderMapper.toResponse(saved);
    }

    @Override
    public OrderResponse modifyOrder(UUID orderId, ModifyOrderRequest request) {
        Order order = findOrder(orderId);
        if (order.getStatus() != PENDING && order.getStatus() != REJECTED) {
            throw new InvalidOrderTransitionException(order.getStatus(), PENDING); // déjà en cuisine, terminée ou annulée
        }
        List<OrderItem> items = buildItems(request.items()); // les prix sont relus dans le menu
        order.setItems(items);
        order.setNotes(cleanText(request.notes()));
        order.setTotal(computeTotal(items));
        order.setStatus(PENDING); // une commande rejetée repart en attente
        order.setRejectionReason(null);
        return OrderMapper.toResponse(orderRepository.save(order));
    }

    @Override
    public OrderResponse cancelItem(UUID orderId, UUID itemId, CancelItemRequest request) {
        Order order = findOrder(orderId);
        if (order.getStatus() != SENT_TO_KITCHEN && order.getStatus() != PREPARING) {
            throw new InvalidOrderTransitionException(order.getStatus(), CANCELLED);
        }
        OrderItem item = order.getItems().stream()
                .filter(candidate -> itemId.equals(candidate.getId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Ligne de commande", itemId));
        if (item.isCancelled()) {
            throw new BusinessRuleException(ErrorCode.BUSINESS_RULE_VIOLATION, "Ce plat est déjà annulé.");
        }
        String reason = cleanText(request.reason());
        if (reason == null) {
            throw new BusinessRuleException(ErrorCode.REASON_REQUIRED, "Un motif est obligatoire pour cette action.");
        }

        item.setCancelled(true);
        item.setCancellationReason(reason);
        order.setTotal(computeTotal(order.getItems())); // le total ne compte plus la ligne annulée
        boolean allCancelled = order.getItems().stream().allMatch(OrderItem::isCancelled);
        if (allCancelled) {
            order.setStatus(CANCELLED); // plus aucun plat à préparer
            order.setCancellationReason("Tous les plats de la commande ont été annulés.");
        }
        Order saved = orderRepository.save(order);

        String dishName = dishRepository.findById(item.getDishId()).map(Dish::getName).orElse("Un plat");
        safely(() -> {
            if (saved.getSessionId() != null) {
                notificationService.notifySession(saved.getSessionId(), NotificationType.ORDER_CANCELLED,
                        "« " + dishName + " » a été annulé de votre commande : " + reason);
            }
            notificationService.notifyRoles(List.of(Role.SERVER), NotificationType.ORDER_CANCELLED,
                    "« " + dishName + " » a été annulé en cuisine (" + tableLabel(saved.getTableId()) + ") : " + reason);
        });
        return OrderMapper.toResponse(saved);
    }

    // ---------- Outils internes ----------

    private Order findOrder(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Commande", orderId));
    }

    // Commande d'une autre session = 404, comme si elle n'existait pas
    private Order findClientOrder(UUID sessionId, UUID orderId) {
        return orderRepository.findById(orderId)
                .filter(order -> sessionId.equals(order.getSessionId()))
                .orElseThrow(() -> new ResourceNotFoundException("Commande", orderId));
    }

    private void requireStaffRole(Role role) {
        if (role != Role.SERVER && role != Role.COOK) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Action non autorisée pour votre rôle.");
        }
    }

    // Construit les lignes à partir du menu : validation des plats et options, calcul des prix unitaires
    private List<OrderItem> buildItems(List<OrderItemRequest> requests) {
        List<OrderItem> items = new ArrayList<>();
        for (OrderItemRequest request : requests) {
            Dish dish = dishRepository.findById(request.dishId())
                    .filter(candidate -> candidate.isPublished() && !candidate.isDeleted())
                    .orElseThrow(() -> new ResourceNotFoundException("Plat", request.dishId()));
            if (!dish.isAvailable()) {
                throw new BusinessRuleException(ErrorCode.DISH_UNAVAILABLE,
                        "Le plat « " + dish.getName() + " » est indisponible.");
            }
            List<UUID> optionIds = (request.optionIds() == null)
                    ? List.of()
                    : request.optionIds().stream().distinct().toList(); // une option choisie deux fois ne compte qu'une fois
            BigDecimal unitPrice = dish.getPrice();
            for (UUID optionId : optionIds) {
                DishOption option = dishOptionRepository.findById(optionId)
                        .filter(candidate -> candidate.isPublished() && !candidate.isDeleted()
                                && candidate.getDishId().equals(dish.getId())) // l'option doit appartenir à CE plat
                        .orElseThrow(() -> new ResourceNotFoundException("Option", optionId));
                unitPrice = unitPrice.add(option.getExtraPrice());
            }
            // Accompagnements partagés (DDP-67) : publiés, non archivés, disponibles et associés à CE plat
            List<UUID> accompanimentIds = (request.accompanimentIds() == null)
                    ? List.of()
                    : request.accompanimentIds().stream().distinct().toList();
            for (UUID accompanimentId : accompanimentIds) {
                Accompaniment accompaniment = accompanimentRepository.findById(accompanimentId)
                        .filter(candidate -> candidate.isPublished() && !candidate.isDeleted() && candidate.isAvailable()
                                && dish.getAccompanimentIds().contains(candidate.getId()))
                        .orElseThrow(() -> new ResourceNotFoundException("Accompagnement", accompanimentId));
                unitPrice = unitPrice.add(accompaniment.getExtraPrice());
            }
            OrderItem item = new OrderItem(UUID.randomUUID(), dish.getId(), request.quantity(), unitPrice,
                    cleanText(request.notes()));
            item.setOptionIds(new ArrayList<>(optionIds));
            item.setAccompanimentIds(new ArrayList<>(accompanimentIds));
            items.add(item);
        }
        return items;
    }

    // Total = somme des lignes non annulées (prix unitaire x quantité)
    private BigDecimal computeTotal(List<OrderItem> items) {
        return items.stream()
                .filter(item -> !item.isCancelled())
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // Statut montré au client : jamais REJECTED, et SENT_TO_KITCHEN reste affiché PENDING
    private static OrderStatus displayedStatus(Order order) {
        return switch (order.getStatus()) {
            case PENDING, SENT_TO_KITCHEN, REJECTED -> PENDING;
            case PREPARING -> PREPARING;
            case COMPLETED -> COMPLETED;
            case CANCELLED -> CANCELLED;
        };
    }

    // Une commande PENDING n'est visible du serveur qu'après le délai d'arrivée
    private boolean isVisibleToServer(Order order) {
        return order.getStatus() != PENDING
                || !order.getCreatedAt().plusSeconds(serverDelaySeconds).isAfter(Instant.now());
    }

    private boolean isVisibleTo(Order order, Role role) {
        return (role == Role.COOK) ? COOK_VISIBLE.contains(order.getStatus()) : isVisibleToServer(order);
    }

    // Alerte serveur : immédiate par défaut (délai 0). Un délai positif reste configurable
    // via app.order.server-delay-seconds pour laisser au client un temps d'annulation.
    private void scheduleServerNotification(Order order) {
        if (serverDelaySeconds <= 0) {
            notifyServerIfStillPending(order.getId()); // aucun délai : le serveur est prévenu tout de suite
            return;
        }
        UUID orderId = order.getId();
        Instant when = order.getCreatedAt().plusSeconds(serverDelaySeconds);
        taskScheduler.schedule(() -> notifyServerIfStillPending(orderId), when);
    }

    // Re-vérifie l'état au moment de l'envoi : si le client a annulé entre-temps, on ne dérange pas le serveur
    private void notifyServerIfStillPending(UUID orderId) {
        safely(() -> orderRepository.findById(orderId)
                .filter(order -> order.getStatus() == PENDING)
                .ifPresent(order -> notificationService.notifyRoles(List.of(Role.SERVER),
                        NotificationType.ORDER_PLACED, "Nouvelle commande (" + tableLabel(order.getTableId()) + ").")));
    }

    private void notifyAfterTransition(Order order, OrderStatus target, String reason) {
        String table = tableLabel(order.getTableId());
        safely(() -> {
            switch (target) {
                case SENT_TO_KITCHEN -> notificationService.notifyRoles(List.of(Role.COOK),
                        NotificationType.ORDER_TRANSFERRED, "Nouvelle commande à préparer (" + table + ").");
                case PREPARING -> {
                    notificationService.notifyRoles(List.of(Role.SERVER),
                            NotificationType.ORDER_PREPARING, "La commande de la " + table + " est en préparation.");
                    notifyClient(order, NotificationType.ORDER_PREPARING,
                            "Votre commande est en cours de cuisson.");
                }
                case COMPLETED -> {
                    notificationService.notifyRoles(List.of(Role.SERVER),
                            NotificationType.ORDER_COMPLETED, "La commande de la " + table + " est prête.");
                    notifyClient(order, NotificationType.ORDER_COMPLETED,
                            "Votre commande est prête, le service arrive.");
                }
                case CANCELLED -> {
                    if (order.getSessionId() != null) {
                        notificationService.notifySession(order.getSessionId(), NotificationType.ORDER_CANCELLED,
                                "Votre commande a été annulée : " + reason); // le motif informe le client
                    }
                    notificationService.notifyRoles(List.of(Role.SERVER), NotificationType.ORDER_CANCELLED,
                            "La commande de la " + table + " a été annulée en cuisine : " + reason);
                }
                default -> { } // REJECTED : le client ne doit pas être informé (il reste sur « en attente »)
            }
        });
        // Diffusion temps réel vers l'écran cuisine (STOMP) en plus des notifications persistantes
        try {
            kdsWebSocketService.notifyOrderStatusChanged(order.getId(), target, actorRoleFor(order, target));
        } catch (RuntimeException e) {
            log.warn("Échec de la diffusion WebSocket KDS pour la commande " + order.getId(), e);
        }
    }

    // Le client suit sa commande en temps réel : il est abonné à /topic/client/session/{sessionId}
    // (CDC §3.1 « Suivi en Temps Réel » et §4.2 « notifications ... via WebSockets »).
    private void notifyClient(Order order, NotificationType type, String message) {
        if (order.getSessionId() != null) {
            notificationService.notifySession(order.getSessionId(), type, message);
        }
    }

    // Le rôle cible pour la diffusion : COOK pour SENT_TO_KITCHEN / PREPARING / COMPLETED / CANCELLED,
    // SERVER pour les autres transitions (l'admin/serveur peut aussi recevoir).
    private Role actorRoleFor(Order order, OrderStatus target) {
        // On déduit le rôle à notifier : on cible le rôle qui vient de consommer la commande.
        // Ici, on simplifie : le cuisinier est notifié pour les transitions qui le concernent,
        // le serveur pour celles qui le concernent. Le service interne gère déjà les destinos.
        // On retourne le rôle "cible" pour que le service décide.
        if (target == OrderStatus.PENDING || target == OrderStatus.REJECTED) {
            // Ces transitions n'arrivent pas via changeStatus selon le rôle autorisé, mais on garde le comportement.
            return Role.SERVER;
        }
        if (target == OrderStatus.CANCELLED) {
            // Pour les annulations (client ou cuisinier), on notifie le serveur.
            return Role.SERVER;
        }
        // SENT_TO_KITCHEN, PREPARING, COMPLETED : notif cuisinier -> on diffuse au cuisinier.
        return Role.COOK;
    }

    private String tableLabel(UUID tableId) {
        return tableRepository.findById(tableId)
                .map(table -> "table n°" + table.getNumber())
                .orElse("table inconnue");
    }

    private static String cleanText(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    // Une notification ne doit jamais faire échouer l'action principale, déjà enregistrée
    private void safely(Runnable notification) {
        try {
            notification.run();
        } catch (RuntimeException e) {
            log.warn("Échec de l'envoi d'une notification", e);
        }
    }
}
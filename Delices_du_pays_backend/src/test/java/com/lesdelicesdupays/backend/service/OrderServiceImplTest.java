package com.lesdelicesdupays.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.TaskScheduler;

import com.lesdelicesdupays.backend.dto.request.CancelItemRequest;
import com.lesdelicesdupays.backend.dto.request.ChangeStatusRequest;
import com.lesdelicesdupays.backend.dto.request.CreateOrderRequest;
import com.lesdelicesdupays.backend.dto.request.ModifyOrderRequest;
import com.lesdelicesdupays.backend.dto.request.OrderItemRequest;
import com.lesdelicesdupays.backend.dto.response.OrderResponse;
import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.enums.NotificationType;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.exception.ApiException;
import com.lesdelicesdupays.backend.exception.BusinessRuleException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.InvalidOrderTransitionException;
import com.lesdelicesdupays.backend.exception.ResourceNotFoundException;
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
import com.lesdelicesdupays.backend.service.implementation.OrderServiceImpl;
import com.lesdelicesdupays.backend.service.interfaces.NotificationService;

/**
 * Tests des règles métier des commandes, sans MongoDB : création, visibilité par rôle,
 * transitions, modification et annulation de lignes.
 */
class OrderServiceImplTest {

    private OrderRepository orderRepository;
    private ClientSessionRepository sessionRepository;
    private RestaurantTableRepository tableRepository;
    private DishRepository dishRepository;
    private DishOptionRepository dishOptionRepository;
    private AccompanimentRepository accompanimentRepository;
    private NotificationService notificationService;
    private TaskScheduler taskScheduler;
    private KdsWebSocketService kdsWebSocketService;
    private OrderServiceImpl service;

    @BeforeEach
    void setUp() {
        orderRepository = mock(OrderRepository.class);
        sessionRepository = mock(ClientSessionRepository.class);
        tableRepository = mock(RestaurantTableRepository.class);
        dishRepository = mock(DishRepository.class);
        dishOptionRepository = mock(DishOptionRepository.class);
        accompanimentRepository = mock(AccompanimentRepository.class);
        notificationService = mock(NotificationService.class);
        taskScheduler = mock(TaskScheduler.class);
        kdsWebSocketService = mock(KdsWebSocketService.class);
        service = new OrderServiceImpl(orderRepository, sessionRepository, tableRepository,
                dishRepository, dishOptionRepository, accompanimentRepository, notificationService, taskScheduler, 0L,
                kdsWebSocketService);
    }

    // ---------- Création ----------

    @Test
    @DisplayName("Une session inconnue est refusée avec 401")
    void sessionInconnueRefusee() {
        when(sessionRepository.findById(any(UUID.class))).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> service.placeOrder(
                UUID.randomUUID(), new CreateOrderRequest(null,
                        List.of(new OrderItemRequest(UUID.randomUUID(), null, null, 1, null)), null)));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    @DisplayName("Une table inactive refuse la commande (409)")
    void tableInactiveRefusee() {
        UUID tableId = UUID.randomUUID();
        when(sessionRepository.findById(any(UUID.class))).thenReturn(Optional.of(activeSession(tableId)));
        when(tableRepository.findById(tableId)).thenReturn(Optional.of(new RestaurantTable(2, false)));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> service.placeOrder(
                UUID.randomUUID(), new CreateOrderRequest(null,
                        List.of(new OrderItemRequest(UUID.randomUUID(), null, null, 1, null)), null)));
        assertEquals(ErrorCode.TABLE_INACTIVE, ex.getErrorCode());
    }

    @Test
    @DisplayName("Un plat indisponible refuse la commande (409)")
    void platIndisponibleRefuse() {
        UUID tableId = UUID.randomUUID();
        when(sessionRepository.findById(any(UUID.class))).thenReturn(Optional.of(activeSession(tableId)));
        when(tableRepository.findById(tableId)).thenReturn(Optional.of(new RestaurantTable(2, true)));
        Dish dish = dish();
        dish.setAvailable(false);
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> service.placeOrder(
                UUID.randomUUID(), new CreateOrderRequest(null,
                        List.of(new OrderItemRequest(dish.getId(), null, null, 1, null)), null)));
        assertEquals(ErrorCode.DISH_UNAVAILABLE, ex.getErrorCode());
    }

    @Test
    @DisplayName("Une option appartenant à un autre plat est refusée avec 404")
    void optionDUnAutrePlatRefusee() {
        UUID tableId = UUID.randomUUID();
        when(sessionRepository.findById(any(UUID.class))).thenReturn(Optional.of(activeSession(tableId)));
        when(tableRepository.findById(tableId)).thenReturn(Optional.of(new RestaurantTable(2, true)));
        Dish dish = dish();
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));
        DishOption foreign = new DishOption("Autre plat", BigDecimal.ZERO, UUID.randomUUID());
        when(dishOptionRepository.findById(foreign.getId())).thenReturn(Optional.of(foreign));

        assertThrows(ResourceNotFoundException.class, () -> service.placeOrder(
                UUID.randomUUID(), new CreateOrderRequest(null,
                        List.of(new OrderItemRequest(dish.getId(), List.of(foreign.getId()), null, 1, null)), null)));
    }

    @Test
    @DisplayName("Le total inclut les options et ignore une option choisie deux fois")
    void totalAvecOptions() {
        UUID tableId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(activeSession(tableId)));
        when(tableRepository.findById(tableId)).thenReturn(Optional.of(new RestaurantTable(2, true)));
        Dish dish = dish();
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));
        DishOption option = new DishOption("Sans piment", new BigDecimal("500"), dish.getId());
        when(dishOptionRepository.findById(option.getId())).thenReturn(Optional.of(option));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = service.placeOrder(sessionId, new CreateOrderRequest("  ",
                List.of(new OrderItemRequest(dish.getId(),
                        List.of(option.getId(), option.getId()), null, 2, "  ")), null));

        assertEquals(new BigDecimal("11000"), response.total());
        assertEquals(1, response.items().get(0).optionIds().size());
        assertEquals(OrderStatus.PENDING, response.status());
        assertEquals(2, response.tableNumber(), "le ticket doit porter le numéro de table lisible");
    }

    @Test
    @DisplayName("Le total inclut le supplément d'un accompagnement partagé (DDP-67)")
    void totalAvecAccompagnement() {
        UUID tableId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(activeSession(tableId)));
        when(tableRepository.findById(tableId)).thenReturn(Optional.of(new RestaurantTable(2, true)));
        Dish dish = dish();
        Accompaniment accompaniment = new Accompaniment("Plantains supplémentaires", new BigDecimal("500"));
        accompaniment.setId(UUID.randomUUID());
        dish.setAccompanimentIds(new ArrayList<>(List.of(accompaniment.getId())));
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));
        when(accompanimentRepository.findById(accompaniment.getId())).thenReturn(Optional.of(accompaniment));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = service.placeOrder(sessionId, new CreateOrderRequest(null,
                List.of(new OrderItemRequest(dish.getId(), null, List.of(accompaniment.getId()), 2, null)), null));

        assertEquals(new BigDecimal("11000"), response.total());
        assertEquals(1, response.items().get(0).accompanimentIds().size());
    }

    @Test
    @DisplayName("Un accompagnement non associé au plat est refusé avec 404 (DDP-67)")
    void accompagnementNonAssocieRefuse() {
        UUID tableId = UUID.randomUUID();
        when(sessionRepository.findById(any(UUID.class))).thenReturn(Optional.of(activeSession(tableId)));
        when(tableRepository.findById(tableId)).thenReturn(Optional.of(new RestaurantTable(2, true)));
        Dish dish = dish();
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));
        Accompaniment foreign = new Accompaniment("Autre plat", BigDecimal.ZERO);
        foreign.setId(UUID.randomUUID());
        when(accompanimentRepository.findById(foreign.getId())).thenReturn(Optional.of(foreign));

        assertThrows(ResourceNotFoundException.class, () -> service.placeOrder(
                UUID.randomUUID(), new CreateOrderRequest(null,
                        List.of(new OrderItemRequest(dish.getId(), null, List.of(foreign.getId()), 1, null)), null)));
    }

    // ---------- Idempotence hors-ligne ----------

    @Test
    @DisplayName("Rejouer une commande déjà reçue renvoie la commande existante sans en créer une seconde")
    void retryOfflineRenvoieLaCommandeExistante() {
        UUID tableId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(activeSession(tableId)));
        Order existing = order(OrderStatus.PENDING, sessionId, tableId, List.of(item(UUID.randomUUID())));
        existing.setClientRequestId("req-123");
        when(orderRepository.findBySessionIdAndClientRequestId(sessionId, "req-123"))
                .thenReturn(Optional.of(existing));

        OrderResponse response = service.placeOrder(sessionId, new CreateOrderRequest(null,
                List.of(new OrderItemRequest(UUID.randomUUID(), null, null, 1, null)), "req-123"));

        assertEquals(existing.getId(), response.id());
        verify(orderRepository, never()).save(any(Order.class));
        verify(tableRepository, never()).findById(any(UUID.class));
    }

    @Test
    @DisplayName("L'identifiant de requête du client est enregistré avec la commande")
    void clientRequestIdEnregistre() {
        UUID tableId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(activeSession(tableId)));
        when(tableRepository.findById(tableId)).thenReturn(Optional.of(new RestaurantTable(2, true)));
        Dish dish = dish();
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));
        when(orderRepository.findBySessionIdAndClientRequestId(sessionId, "req-456"))
                .thenReturn(Optional.empty());
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        service.placeOrder(sessionId, new CreateOrderRequest(null,
                List.of(new OrderItemRequest(dish.getId(), null, null, 1, null)), "req-456"));

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        assertEquals("req-456", captor.getValue().getClientRequestId());
        assertEquals(sessionId, captor.getValue().getSessionId());
    }

    @Test
    @DisplayName("Un identifiant de requête vide est ignoré (comportement inchangé)")
    void clientRequestIdVideIgnore() {
        UUID tableId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(activeSession(tableId)));
        when(tableRepository.findById(tableId)).thenReturn(Optional.of(new RestaurantTable(2, true)));
        Dish dish = dish();
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        service.placeOrder(sessionId, new CreateOrderRequest(null,
                List.of(new OrderItemRequest(dish.getId(), null, null, 1, null)), "   "));

        verify(orderRepository, never()).findBySessionIdAndClientRequestId(any(UUID.class), any());
        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        assertNull(captor.getValue().getClientRequestId());
    }

    @Test
    @DisplayName("Deux retries simultanés : la course sur l'index unique renvoie la commande gagnante")
    void retrySimultaneRelitLaCommandeGagnante() {
        UUID tableId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(activeSession(tableId)));
        when(tableRepository.findById(tableId)).thenReturn(Optional.of(new RestaurantTable(2, true)));
        Dish dish = dish();
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));
        Order winner = order(OrderStatus.PENDING, sessionId, tableId, List.of(item(UUID.randomUUID())));
        winner.setClientRequestId("req-789");
        when(orderRepository.findBySessionIdAndClientRequestId(sessionId, "req-789"))
                .thenReturn(Optional.empty())        // premier passage : rien en base...
                .thenReturn(Optional.of(winner));    // ...puis relecture après la collision
        when(orderRepository.save(any(Order.class)))
                .thenThrow(new DuplicateKeyException("idx_session_clientRequestId"));

        OrderResponse response = service.placeOrder(sessionId, new CreateOrderRequest(null,
                List.of(new OrderItemRequest(dish.getId(), null, null, 1, null)), "req-789"));

        assertEquals(winner.getId(), response.id());
    }

    // ---------- Annulation client ----------

    @Test
    @DisplayName("Une commande déjà en cuisine ne peut plus être annulée par le client")
    void annulationClientRefuseeApresEnvoi() {
        UUID sessionId = UUID.randomUUID();
        Order order = order(OrderStatus.PREPARING, sessionId, UUID.randomUUID(), List.of(item(UUID.randomUUID())));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.cancelByClient(sessionId, order.getId()));
        assertEquals(ErrorCode.INVALID_ORDER_TRANSITION, ex.getErrorCode());
    }

    @Test
    @DisplayName("La commande d'une autre session est introuvable (404)")
    void commandeDUneAutreSessionIntrouvable() {
        UUID sessionId = UUID.randomUUID();
        Order order = order(OrderStatus.PENDING, sessionId, UUID.randomUUID(), List.of(item(UUID.randomUUID())));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThrows(ResourceNotFoundException.class,
                () -> service.cancelByClient(UUID.randomUUID(), order.getId()));
    }

    // ---------- Transitions personnel ----------

    @Test
    @DisplayName("Un cuisinier ne peut pas envoyer une commande en cuisine (403)")
    void cuisinierNePeutPasEnvoyerEnCuisine() {
        Order order = order(OrderStatus.SENT_TO_KITCHEN, UUID.randomUUID(), UUID.randomUUID(),
                List.of(item(UUID.randomUUID())));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        ApiException ex = assertThrows(ApiException.class, () -> service.changeStatus(order.getId(),
                new ChangeStatusRequest(OrderStatus.SENT_TO_KITCHEN, null), Role.COOK));
        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
    }

    @Test
    @DisplayName("Une transition interdite renvoie 409")
    void transitionInterdite() {
        Order order = order(OrderStatus.COMPLETED, UUID.randomUUID(), UUID.randomUUID(),
                List.of(item(UUID.randomUUID())));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderTransitionException.class, () -> service.changeStatus(order.getId(),
                new ChangeStatusRequest(OrderStatus.PREPARING, null), Role.COOK));
    }

    @Test
    @DisplayName("Un rejet sans motif est refusé (400)")
    void rejetSansMotifRefuse() {
        Order order = order(OrderStatus.PENDING, UUID.randomUUID(), UUID.randomUUID(),
                List.of(item(UUID.randomUUID())));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.changeStatus(order.getId(),
                        new ChangeStatusRequest(OrderStatus.REJECTED, "   "), Role.SERVER));
        assertEquals(ErrorCode.REASON_REQUIRED, ex.getErrorCode());
    }

    @Test
    @DisplayName("Le serveur envoie une commande en cuisine et le KDS est notifié")
    void envoiEnCuisineDiffuseAuKds() {
        Order order = order(OrderStatus.PENDING, UUID.randomUUID(), UUID.randomUUID(),
                List.of(item(UUID.randomUUID())));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = service.changeStatus(order.getId(),
                new ChangeStatusRequest(OrderStatus.SENT_TO_KITCHEN, null), Role.SERVER);

        assertEquals(OrderStatus.SENT_TO_KITCHEN, response.status());
        verify(kdsWebSocketService).notifyOrderStatusChanged(eq(order.getId()),
                eq(OrderStatus.SENT_TO_KITCHEN), eq(Role.COOK));
    }

    @Test
    @DisplayName("Le client est notifié en préparation puis quand la commande est prête")
    void clientNotifiePreparationEtService() {
        UUID sessionId = UUID.randomUUID();
        Order order = order(OrderStatus.SENT_TO_KITCHEN, sessionId, UUID.randomUUID(),
                List.of(item(UUID.randomUUID())));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        service.changeStatus(order.getId(), new ChangeStatusRequest(OrderStatus.PREPARING, null), Role.COOK);
        service.changeStatus(order.getId(), new ChangeStatusRequest(OrderStatus.COMPLETED, null), Role.COOK);

        verify(notificationService).notifySession(eq(sessionId), eq(NotificationType.ORDER_PREPARING), anyString());
        verify(notificationService).notifySession(eq(sessionId), eq(NotificationType.ORDER_COMPLETED), anyString());
        assertNotNull(order.getCompletedAt(), "le passage en COMPLETED horodate la fin de préparation");
    }

    @Test
    @DisplayName("Sans délai serveur, la commande est signalée au serveur immédiatement")
    void alerteServeurImmediateSansDelai() {
        UUID tableId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(activeSession(tableId)));
        when(tableRepository.findById(tableId)).thenReturn(Optional.of(new RestaurantTable(4, true)));
        Dish dish = dish();
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderRepository.findById(any(UUID.class)))
                .thenAnswer(inv -> Optional.of(order(OrderStatus.PENDING, sessionId, tableId, List.of())));

        service.placeOrder(sessionId, new CreateOrderRequest(null,
                List.of(new OrderItemRequest(dish.getId(), null, null, 1, null)), null));

        verify(notificationService).notifyRoles(eq(List.of(Role.SERVER)), eq(NotificationType.ORDER_PLACED),
                anyString());
        verify(taskScheduler, never()).schedule(any(Runnable.class), any(java.time.Instant.class));
    }

    // ---------- Annulation d'une ligne ----------

    @Test
    @DisplayName("Annuler la dernière ligne annule la commande et remet le total à zéro")
    void annulationDerniereLigne() {
        UUID dishId = UUID.randomUUID();
        OrderItem line = item(dishId);
        Order order = order(OrderStatus.SENT_TO_KITCHEN, UUID.randomUUID(), UUID.randomUUID(), List.of(line));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = service.cancelItem(order.getId(), line.getId(),
                new CancelItemRequest("Rupture de stock"));

        assertEquals(OrderStatus.CANCELLED, response.status());
        assertEquals(BigDecimal.ZERO, response.total());
        assertTrue(response.items().get(0).cancelled());
    }

    @Test
    @DisplayName("Une ligne déjà annulée ne peut pas être annulée deux fois")
    void ligneDejaAnnulee() {
        OrderItem line = item(UUID.randomUUID());
        line.setCancelled(true);
        Order order = order(OrderStatus.SENT_TO_KITCHEN, UUID.randomUUID(), UUID.randomUUID(), List.of(line));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.cancelItem(order.getId(), line.getId(), new CancelItemRequest("Rupture")));
        assertEquals(ErrorCode.BUSINESS_RULE_VIOLATION, ex.getErrorCode());
    }

    @Test
    @DisplayName("Une ligne ne peut pas être annulée sur une commande en attente")
    void annulationLigneSurCommandeEnAttenteRefusee() {
        OrderItem line = item(UUID.randomUUID());
        Order order = order(OrderStatus.PENDING, UUID.randomUUID(), UUID.randomUUID(), List.of(line));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderTransitionException.class,
                () -> service.cancelItem(order.getId(), line.getId(), new CancelItemRequest("Rupture")));
    }

    // ---------- Modification et visibilité ----------

    @Test
    @DisplayName("Une commande déjà en préparation ne peut plus être modifiée")
    void modificationRefuseeEnPreparation() {
        Order order = order(OrderStatus.PREPARING, UUID.randomUUID(), UUID.randomUUID(),
                List.of(item(UUID.randomUUID())));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderTransitionException.class, () -> service.modifyOrder(order.getId(),
                new ModifyOrderRequest(null, List.of(new OrderItemRequest(UUID.randomUUID(), null, null, 1, null)))));
    }

    @Test
    @DisplayName("Le cuisinier ne voit pas les commandes PENDING")
    void cuisinierNeVoitPasLesCommandesEnAttente() {
        Order pending = order(OrderStatus.PENDING, UUID.randomUUID(), UUID.randomUUID(),
                List.of(item(UUID.randomUUID())));
        Order sent = order(OrderStatus.SENT_TO_KITCHEN, UUID.randomUUID(), UUID.randomUUID(),
                List.of(item(UUID.randomUUID())));
        when(orderRepository.findByStatusInOrderByCreatedAtAsc(any())).thenReturn(List.of(pending, sent));

        List<OrderResponse> result = service.listOrders(null, Role.COOK);

        assertEquals(1, result.size());
        assertEquals(OrderStatus.SENT_TO_KITCHEN, result.get(0).status());
    }

    @Test
    @DisplayName("Un administrateur ne peut pas piloter la file des commandes (403)")
    void adminRefuseSurLesCommandes() {
        ApiException ex = assertThrows(ApiException.class, () -> service.listOrders(null, Role.ADMIN));
        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
    }

    // ---------- Outils ----------

    private static ClientSession activeSession(UUID tableId) {
        ClientSession session = new ClientSession(tableId, "jeton");
        session.setStatus(SessionStatus.ACTIVE);
        return session;
    }

    private static Dish dish() {
        Dish dish = new Dish("Poulet DG", null, new BigDecimal("5000"), UUID.randomUUID());
        dish.setAvailable(true);
        dish.setPublished(true);
        return dish;
    }

    private static OrderItem item(UUID dishId) {
        return new OrderItem(UUID.randomUUID(), dishId, 2, new BigDecimal("5000"), null);
    }

    private static Order order(OrderStatus status, UUID sessionId, UUID tableId, List<OrderItem> items) {
        Order order = new Order(tableId, status, null, items, null, null, new BigDecimal("10000"));
        order.setSessionId(sessionId);
        return order;
    }
}

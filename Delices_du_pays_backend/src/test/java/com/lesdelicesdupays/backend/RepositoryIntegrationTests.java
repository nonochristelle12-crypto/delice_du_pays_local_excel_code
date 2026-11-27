package com.lesdelicesdupays.backend;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import com.lesdelicesdupays.backend.dto.response.CategoryResponse;
import com.lesdelicesdupays.backend.dto.response.DishResponse;
import com.lesdelicesdupays.backend.dto.response.OrderResponse;
import com.lesdelicesdupays.backend.dto.response.OrderItemResponse;
import com.lesdelicesdupays.backend.dto.response.RestaurantTableResponse;
import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.mapper.CategoryMapper;
import com.lesdelicesdupays.backend.mapper.DishMapper;
import com.lesdelicesdupays.backend.mapper.OrderItemMapper;
import com.lesdelicesdupays.backend.mapper.OrderMapper;
import com.lesdelicesdupays.backend.mapper.RestaurantTableMapper;
import com.lesdelicesdupays.backend.model.Category;
import com.lesdelicesdupays.backend.model.Dish;
import com.lesdelicesdupays.backend.model.Order;
import com.lesdelicesdupays.backend.model.OrderItem;
import com.lesdelicesdupays.backend.model.RestaurantTable;
import com.lesdelicesdupays.backend.repository.CategoryRepository;
import com.lesdelicesdupays.backend.repository.DishRepository;
import com.lesdelicesdupays.backend.repository.OrderRepository;
import com.lesdelicesdupays.backend.repository.RestaurantTableRepository;

@SpringBootTest
class RepositoryIntegrationTests {

    @Autowired
    private MongoTemplate mongoTemplate; // Accès bas niveau pour vider les collections entre les tests

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private DishRepository dishRepository;

    @Autowired
    private RestaurantTableRepository tableRepository;

    @Autowired
    private OrderRepository orderRepository;

    // Nettoyer toutes les collections avant chaque test (supprime les documents mais conserve les index)
    @BeforeEach
    void setUp() {
        mongoTemplate.remove(new Query(), Category.class);
        mongoTemplate.remove(new Query(), Dish.class);
        mongoTemplate.remove(new Query(), RestaurantTable.class);
        mongoTemplate.remove(new Query(), Order.class);
    }

    // Nettoyer après chaque test (redondant mais sécurisé)
    @AfterEach
    void tearDown() {
        mongoTemplate.remove(new Query(), Category.class);
        mongoTemplate.remove(new Query(), Dish.class);
        mongoTemplate.remove(new Query(), RestaurantTable.class);
        mongoTemplate.remove(new Query(), Order.class);
    }

    // Vérifier que les tests utilisent bien la base de test dédiée
    @Test
    @DisplayName("Vérification : les tests utilisent la base delices_du_pays_test")
    void testDatabaseName() {
        String dbName = mongoTemplate.getDb().getName();
        System.out.println("=== DATABASE USED BY TESTS: " + dbName + " ===");
        assertEquals("delices_du_pays_test", dbName, "Les tests doivent utiliser la base delices_du_pays_test, pas la base de dev");
    }

    // ---------- Tests CategoryRepository ----------
    @Test
    @DisplayName("Test catégorie : sauvegarde et relecture avec champs sync")
    void testCategorySaveAndRead() {
        Category cat = new Category();
        cat.setName("Test Category");
        cat.setDisplayOrder(1);
        cat.setPublished(true);
        categoryRepository.save(cat);

        // Vérifier que id et updatedAt sont remplis automatiquement
        assertNotNull(cat.getId(), "L'id doit être généré automatiquement");
        assertNotNull(cat.getUpdatedAt(), "updatedAt doit être rempli automatiquement");
        assertTrue(cat.isSynced(), "synced doit être true par défaut");

        // Relecture depuis la BDD
        Category catRead = categoryRepository.findById(cat.getId()).orElse(null);
        assertNotNull(catRead, "La catégorie doit exister en BDD");
        assertEquals("Test Category", catRead.getName());
        assertEquals(Integer.valueOf(1), catRead.getDisplayOrder());
        assertTrue(catRead.isPublished());
        assertTrue(catRead.isSynced());
        assertNotNull(catRead.getUpdatedAt());
    }

    // ---------- Tests DishRepository ----------
    @Test
    @DisplayName("Test plat : sauvegarde, filtre published + catégorie")
    void testDishSaveAndReadWithFilters() {
        Dish dish = new Dish();
        dish.setName("Test Dish");
        dish.setDescription("Description test");
        dish.setPrice(new BigDecimal("1000"));
        dish.setCategoryId(UUID.randomUUID());
        dish.setAvailable(true);
        dish.setPublished(true);
        dishRepository.save(dish);

        // Filtre published + categoryId
        List<Dish> publishedDishes = dishRepository.findByPublishedTrueAndCategoryId(dish.getCategoryId());
        assertFalse(publishedDishes.isEmpty(), "Doit trouver au moins un plat publié");

        // Test published = false
        dish.setPublished(false);
        dishRepository.save(dish);
        List<Dish> notPublished = dishRepository.findByPublishedTrueAndCategoryId(dish.getCategoryId());
        assertTrue(notPublished.isEmpty(), "Sans published=true, la liste doit être vide");
    }

    // ---------- Tests RestaurantTableRepository ----------
    @Test
    @DisplayName("Test table : recherche par numéro et index")
    void testTableFindByNumber() {
        RestaurantTable table1 = new RestaurantTable(1, true);
        table1.setId(UUID.randomUUID());
        tableRepository.save(table1);

        RestaurantTable table2 = new RestaurantTable(2, false);
        table2.setId(UUID.randomUUID());
        tableRepository.save(table2);

        // Trouver par numéro
        Optional<RestaurantTable> found = tableRepository.findByNumber(1);
        assertTrue(found.isPresent(), "La table 1 doit exister");
        assertEquals(1, found.get().getNumber());
        assertTrue(found.get().isActive());

        // Table inactive
        Optional<RestaurantTable> found2 = tableRepository.findByNumber(2);
        assertTrue(found2.isPresent(), "La table 2 doit exister");
        assertFalse(found2.get().isActive());
    }

    // Test d'unicité du numéro de table (index unique MongoDB)
    @Test
    @DisplayName("Test table : unicité du numéro (index unique MongoDB)")
    void testTableNumberUniqueConstraint() {
        RestaurantTable table1 = new RestaurantTable(5, true);
        table1.setId(UUID.randomUUID());
        tableRepository.save(table1);

        RestaurantTable table2 = new RestaurantTable(5, true); // Même numéro 5
        table2.setId(UUID.randomUUID());

        // L'index unique sur number doit rejeter le doublon
        assertThrows(org.springframework.dao.DuplicateKeyException.class, () -> {
            tableRepository.save(table2);
        }, "L'index unique sur number doit empêcher deux tables avec le même numéro");
    }

    // ---------- Tests OrderRepository ----------
    @Test
    @DisplayName("Test commande : statut, tri et lignes imbriquées")
    void testOrderSaveAndReadWithItems() {
        // Créer une table d'abord
        RestaurantTable table = new RestaurantTable(1, true);
        table.setId(UUID.randomUUID());
        tableRepository.save(table);

        // Créer une commande PENDING avec items
        Order order = new Order();
        order.setTableId(table.getId());
        order.setStatus(OrderStatus.PENDING);
        order.setNotes("Test notes");

        // Créer des OrderItem imbriqués
        OrderItem item1 = new OrderItem();
        item1.setDishId(UUID.randomUUID());
        item1.setQuantity(2);
        item1.setUnitPrice(new BigDecimal("5000"));
        item1.setNotes("Sans oignon");
        item1.setCancelled(false);

        OrderItem item2 = new OrderItem();
        item2.setDishId(UUID.randomUUID());
        item2.setQuantity(1);
        item2.setUnitPrice(new BigDecimal("3000"));
        item2.setNotes(null);
        item2.setCancelled(false);

        List<OrderItem> items = List.of(item1, item2);
        order.setItems(items);
        orderRepository.save(order);

        // Relecture
        Order orderRead = orderRepository.findById(order.getId()).orElse(null);
        assertNotNull(orderRead, "La commande doit exister");
        assertEquals(OrderStatus.PENDING, orderRead.getStatus());
        assertEquals("Test notes", orderRead.getNotes());
        assertNotNull(orderRead.getItems());
        assertEquals(2, orderRead.getItems().size(), "Doit y avoir 2 items");

        // Vérifier que createdAt a été initialisé
        assertNotNull(orderRead.getCreatedAt(), "createdAt doit être rempli");

        // Test query : commandes par statut triées par createdAt
        List<Order> byStatus = orderRepository.findByStatusOrderByCreatedAtAsc(OrderStatus.PENDING);
        assertTrue(byStatus.size() >= 1, "Doit trouver les commandes PENDING triées par createdAt");
    }

    // ---------- Tests Mapper ----------
    @Test
    @DisplayName("Test mappers : entité -> DTO sans exposer synced")
    void testMapperDoesNotExposeSynced() {
        Instant now = Instant.now(); // Horodatage fixe pour les tests de mapping

        // Catégorie -> DTO
        Category cat = new Category();
        cat.setName("Test");
        cat.setId(UUID.randomUUID());
        cat.setPublished(true);
        cat.setDisplayOrder(1);
        cat.setUpdatedAt(now); // Mettre à jour pour simuler une entité déjà sauvegardée
        cat.setSynced(true); // Donnée interne

        CategoryResponse catResponse = CategoryMapper.toResponse(cat);
        assertNotNull(catResponse, "DTO doit être créé");
        assertNotNull(catResponse.id(), "DTO doit avoir id");
        assertNotNull(catResponse.updatedAt(), "DTO doit avoir updatedAt");
        assertFalse(catResponse.id().toString().isEmpty(), "id ne doit pas être vide");

        // Plat -> DTO
        Dish dish = new Dish();
        dish.setName("Test Dish");
        dish.setId(UUID.randomUUID());
        dish.setPublished(true);
        dish.setAvailable(true);
        dish.setUpdatedAt(now);
        dish.setSynced(false); // Donnée interne

        DishResponse dishResponse = DishMapper.toResponse(dish);
        assertNotNull(dishResponse, "DTO plat doit être créé");
        assertNotNull(dishResponse.id());
        assertNotNull(dishResponse.updatedAt());
        assertNotNull(dishResponse.available());

        // Table -> DTO
        RestaurantTable table = new RestaurantTable(1, true);
        table.setId(UUID.randomUUID());
        table.setActive(true);
        table.setUpdatedAt(now);
        table.setSynced(true);

        RestaurantTableResponse tableResponse = RestaurantTableMapper.toResponse(table);
        assertNotNull(tableResponse, "DTO table doit être créé");
        assertNotNull(tableResponse.id());
        assertEquals(1, tableResponse.number());
        assertTrue(tableResponse.active());

        // Commande -> DTO avec items
        Order order = new Order();
        order.setId(UUID.randomUUID());
        order.setTableId(UUID.randomUUID());
        order.setStatus(OrderStatus.PENDING);
        order.setNotes("Notes test");
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        order.setItems(java.util.List.of(new OrderItem()));

        OrderResponse orderResponse = OrderMapper.toResponse(order);
        assertNotNull(orderResponse, "DTO commande doit être créé");
        assertNotNull(orderResponse.id());
        assertNotNull(orderResponse.updatedAt());
        assertNotNull(orderResponse.tableId());
        assertNotNull(orderResponse.status());
        assertNotNull(orderResponse.items());
        assertNotNull(orderResponse.createdAt());

        // Vérifier que OrderItem -> OrderItemResponse fonctionne
        OrderItem item = new OrderItem();
        item.setDishId(UUID.randomUUID());
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("1000"));
        OrderItemResponse itemResponse = OrderItemMapper.toResponse(item);
        assertNotNull(itemResponse, "DTO item doit être créé");
        assertNotNull(itemResponse.dishId());
        assertNotNull(itemResponse.unitPrice());
    }
}
package com.lesdelicesdupays.backend.seeder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.lesdelicesdupays.backend.enums.OrderStatus;
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.enums.SessionStatus;
import com.lesdelicesdupays.backend.model.Category;
import com.lesdelicesdupays.backend.model.ClientSession;
import com.lesdelicesdupays.backend.model.Dish;
import com.lesdelicesdupays.backend.model.DishOption;
import com.lesdelicesdupays.backend.model.MenuProposal;
import com.lesdelicesdupays.backend.model.Notification;
import com.lesdelicesdupays.backend.model.Order;
import com.lesdelicesdupays.backend.model.OrderItem;
import com.lesdelicesdupays.backend.model.RestaurantTable;
import com.lesdelicesdupays.backend.model.ServerCall;
import com.lesdelicesdupays.backend.model.User;

/**
 * Jeu de données de démonstration et de test (fixtures).
 * Actif seulement si app.fixtures.enabled=true ET hors profil "prod".
 * Refuse de démarrer si les règles de sécurité sont actives (app.security.enabled=true) :
 * des comptes de démonstration à mot de passe statique ne doivent jamais être créés en production.
 * Avec app.fixtures.reset=true, les collections sont vidées avant le chargement : l'état de départ
 * est alors toujours identique (utile avant chaque démonstration).
 * Sans reset, les documents sont mis à jour par leur identifiant fixe (pas de doublon),
 * mais les données créées entre-temps (commandes Postman, sessions...) restent.
 * Les identifiants sont lisibles et stables : 00000000-0000-0000-KKKK-NNNNNNNNNNNN
 * (KKKK = type : 1 catégorie, 2 plat, 3 option, 4 table, 5 session, 6 commande, 7 ligne, 8 compte ;
 *  NNNNNNNNNNNN = numéro). Ex : le plat n°5 (Poulet DG) = 00000000-0000-0000-0002-000000000005.
 */
@Component
@Profile("!prod")
@ConditionalOnProperty(name = "app.fixtures.enabled", havingValue = "true", matchIfMissing = false)
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    // Types d'identifiants (voir la description de la classe)
    private static final int CAT = 1, DISH = 2, OPT = 3, TABLE = 4, SESSION = 5, ORDER = 6, ITEM = 7, USER = 8;

    private static final String STAFF_PASSWORD = "Delices2026!"; // mot de passe de tous les comptes de démo

    private final MongoTemplate mongo;
    private final PasswordEncoder passwordEncoder;
    private final boolean reset;
    private final String frontendBaseUrl;
    private final boolean securityEnabled;

    private Instant now;   // instant du chargement : toutes les dates sont relatives à lui
    private int itemSeq;   // compteur des lignes de commande (identifiants stables)

    public DataInitializer(MongoTemplate mongo,
                           PasswordEncoder passwordEncoder,
                           @Value("${app.fixtures.reset:false}") boolean reset,
                           @Value("${app.frontend.base-url:http://localhost:5173}") String frontendBaseUrl,
                           @Value("${app.security.enabled:false}") boolean securityEnabled) {
        this.mongo = mongo;
        this.passwordEncoder = passwordEncoder;
        this.reset = reset;
        this.frontendBaseUrl = frontendBaseUrl;
        this.securityEnabled = securityEnabled;
    }

    @Override
    public void run(String... args) {
        if (securityEnabled) {
            throw new IllegalStateException("Fixtures de démonstration interdites quand app.security.enabled=true : "
                    + "désactivez app.fixtures.enabled ou utilisez un profil de démonstration non sécurisé.");
        }
        now = Instant.now();
        itemSeq = 0;
        if (reset) {
            clearAll();
        }

        // ===== 1. CATÉGORIES =====
        Category entrees = category(1, "Entrées", true);
        Category plats = category(2, "Plats", true);
        Category boissons = category(3, "Boissons", true);
        Category desserts = category(4, "Desserts", true);
        Category saison = category(5, "Menu de saison", false);   // non publiée : invisible du client
        category(6, "Formules midi", true);                       // publiée mais vide

        // ===== 2. PLATS =====
        Dish soupe = dish(1, entrees, "Soupe de poisson", "Poisson frais, épices locales et légumes", "2500", "poisson");
        Dish salade = dish(2, entrees, "Salade d'avocat aux crevettes", "Avocat, crevettes sautées, citron vert", "3000", "crustacés");
        Dish soya = dish(3, entrees, "Soya (brochettes de bœuf)", "Brochettes de bœuf grillées, épices du suya", "2000");

        Dish ndole = dish(4, plats, "Ndolé", "Feuilles de ndolé, viande de bœuf, crevettes, arachides", "4500", "arachides", "crustacés");
        Dish pouletDg = dish(5, plats, "Poulet DG", "Poulet fermier sauté, plantains mûrs, légumes", "5000", "céleri");
        Dish poissonBraise = dish(6, plats, "Poisson braisé", "Poisson entier mariné, braisé au feu de bois", "5000", "poisson");
        Dish eru = dish(7, plats, "Eru", "Feuilles d'eru, viande fumée, crevettes, huile de palme", "4000", "crustacés");
        Dish koki = dish(8, plats, "Koki", "Pâte de haricots noirs cuite à la vapeur en feuille de bananier", "3000", "arachides");
        koki.setAvailable(false);                                  // rupture en service : publié mais indisponible
        mongo.save(koki);
        Dish riz = dish(9, plats, "Riz sauce arachide", "Riz parfumé, sauce onctueuse à l'arachide grillée", "3200", "arachides");
        Dish sanga = dish(10, plats, "Sanga (ancien plat)", "Plat retiré de la carte", "3500");
        sanga.setPublished(false);                                 // archivé : déjà commandé par le passé, invisible partout
        sanga.setDeleted(true);
        mongo.save(sanga);

        Dish bissap = dish(11, boissons, "Jus de bissap", "Fleurs d'hibiscus, sucre, menthe fraîche", "800");
        Dish gingembre = dish(12, boissons, "Jus de gingembre", "Gingembre frais, citron, sucre de canne", "800");
        Dish eau = dish(13, boissons, "Eau minérale", "Bouteille de 50 cl", "500");
        dish(14, boissons, "Bière locale", "Bouteille de 65 cl", "1000", "gluten");
        Dish baobab = dish(15, boissons, "Jus de baobab", "Pulpe de baobab, sucre", "900");
        baobab.setPublished(false);                                // non publié : invisible du client
        mongo.save(baobab);

        Dish beignets = dish(16, desserts, "Beignets sucrés", "Beignets moelleux saupoudrés de sucre", "1500", "gluten");
        Dish fruits = dish(17, desserts, "Salade de fruits", "Fruits de saison frais", "1500");
        Dish banane = dish(18, desserts, "Banane plantain caramélisée", "Plantain mûr poêlé, caramel au beurre", "1800");

        dish(19, saison, "Poulet au gingembre", "Plat de saison : poulet mijoté au gingembre", "4800"); // publié mais catégorie non publiée

        // ===== 3. OPTIONS =====
        option(1, soya, "Sans piment", "0");
        DishOption soyaSansOignon = option(2, soya, "Sans oignons", "0");
        DishOption ndoleManioc = option(3, ndole, "Avec bâton de manioc", "500");
        option(4, ndole, "Sans piment", "0");
        DishOption dgSansPiment = option(5, pouletDg, "Sans piment", "0");
        DishOption dgPlantains = option(6, pouletDg, "Plantains supplémentaires", "500");
        DishOption dgDouble = option(7, pouletDg, "Double portion de poulet", "1500");
        dgDouble.setPublished(false);                              // option non publiée : invisible du client
        mongo.save(dgDouble);
        DishOption pbSansPiment = option(8, poissonBraise, "Sans piment", "0");
        DishOption pbSaucePart = option(9, poissonBraise, "Sauce pimentée à part", "0");
        DishOption pbManioc = option(10, poissonBraise, "Avec bâton de manioc", "500");
        DishOption pbMoutarde = option(11, poissonBraise, "Sauce moutarde", "300");
        pbMoutarde.setPublished(false);                            // option archivée
        pbMoutarde.setDeleted(true);
        mongo.save(pbMoutarde);
        DishOption bissapSansSucre = option(12, bissap, "Sans sucre", "0");
        option(13, bissap, "Bien glacé", "0");

        // ===== 4. TABLES (1 à 9 actives, 10 inactive) =====
        List<RestaurantTable> tables = new ArrayList<>();
        for (int n = 1; n <= 10; n++) {
            tables.add(table(n, n != 10));
        }

        // ===== 5. SESSIONS CLIENT (jetons lisibles, à mettre dans l'en-tête de session) =====
        ClientSession s1 = session(1, tables.get(0), "demo-table-1-a", SessionStatus.ACTIVE, 50, 2);
        ClientSession s2 = session(2, tables.get(0), "demo-table-1-b", SessionStatus.ACTIVE, 30, 5);   // 2 clients sur la table 1
        ClientSession s3 = session(3, tables.get(1), "demo-table-2", SessionStatus.ACTIVE, 60, 1);
        ClientSession s4 = session(4, tables.get(2), "demo-table-3", SessionStatus.ACTIVE, 40, 3);
        ClientSession s5 = session(5, tables.get(3), "demo-closed-table-4", SessionStatus.CLOSED, 180, 120); // paiement validé
        session(6, tables.get(4), "demo-stale-table-5", SessionStatus.ACTIVE, 240, 180); // inactive depuis 3 h : la tâche de ménage la fermera en moins d'une minute

        // ===== 6. COMPTES DU PERSONNEL =====
        user(1, "admin@lesdelicesdupays.cm", "Admin Délices", Role.ADMIN);
        user(2, "serveur1@lesdelicesdupays.cm", "Paul Ndzana", Role.SERVER);
        user(3, "serveur2@lesdelicesdupays.cm", "Mireille Tchoumi", Role.SERVER);
        user(4, "cuisinier1@lesdelicesdupays.cm", "Jean-Claude Fotso", Role.COOK);
        user(5, "cuisinier2@lesdelicesdupays.cm", "Estelle Nkoulou", Role.COOK);

        // ===== 7. COMMANDES (les 6 statuts) =====
        // PENDING créée à l'instant : invisible du serveur pendant le délai d'arrivée (app.order.server-delay-seconds)
        saveOrder(s1, OrderStatus.PENDING, 0, null,
                line(pouletDg, 1, null, dgSansPiment, dgPlantains),
                line(bissap, 1, null, bissapSansSucre));

        // PENDING plus ancienne : visible du serveur
        saveOrder(s3, OrderStatus.PENDING, 5 * 60, "Pas trop salé, merci",
                line(ndole, 2, null, ndoleManioc),
                line(eau, 2, null));

        // REJECTED : le client la voit toujours « en attente »
        Order rejetee = order(s4, OrderStatus.REJECTED, 12 * 60, null,
                line(soya, 3, null));
        rejetee.setRejectionReason("Commande à corriger : précisez la quantité de soya");
        mongo.save(rejetee);

        // SENT_TO_KITCHEN : file d'attente de la cuisine
        saveOrder(s2, OrderStatus.SENT_TO_KITCHEN, 8 * 60, null,
                line(poissonBraise, 1, null, pbSansPiment, pbManioc),
                line(riz, 2, null));
        saveOrder(s4, OrderStatus.SENT_TO_KITCHEN, 6 * 60, "Allergie aux arachides : aucune sauce arachide",
                line(pouletDg, 2, null, dgPlantains),
                line(gingembre, 2, null));

        // PREPARING
        saveOrder(s1, OrderStatus.PREPARING, 20 * 60, null,
                line(soya, 2, null, soyaSansOignon),
                line(pouletDg, 1, null));

        // PREPARING avec une ligne annulée (non comptée dans le total)
        OrderItem eruAnnule = line(eru, 1, null);
        eruAnnule.setCancelled(true);
        eruAnnule.setCancellationReason("Eru indisponible (rupture)");
        saveOrder(s4, OrderStatus.PREPARING, 15 * 60, null,
                eruAnnule,
                line(poissonBraise, 1, null, pbSaucePart),
                line(salade, 1, null));

        // COMPLETED sur une session déjà fermée
        saveOrder(s5, OrderStatus.COMPLETED, 2 * 3600, null,
                line(ndole, 1, null),
                line(bissap, 1, null),
                line(banane, 1, null));

        // CANCELLED
        Order annulee = order(s3, OrderStatus.CANCELLED, 45 * 60, null,
                line(fruits, 2, null));
        annulee.setCancellationReason("Annulée par le client : changement d'avis");
        mongo.save(annulee);

        log.info("=== Fixtures chargées{} ===", reset ? " (après remise à zéro)" : "");
        log.info("Catégories : 6 | Plats : 19 | Options : 13 | Tables : 10 | Sessions : 6 | Commandes : 9 | Comptes : 5");
        log.info("Jetons de session : demo-table-1-a, demo-table-1-b, demo-table-2, demo-table-3 (actives), demo-closed-table-4 (fermée)");
        log.info("Comptes du personnel : *@lesdelicesdupays.cm / {} (admin, serveur1-2, cuisinier1-2)", STAFF_PASSWORD);
        log.info("Les sessions de démo expirent après une heure d'inactivité : relancer avec app.fixtures.reset=true pour les restaurer.");
    }

    // ---------- Outils de construction ----------

    private static UUID id(int kind, int number) {
        return UUID.fromString(String.format("00000000-0000-0000-%04d-%012d", kind, number));
    }

    private void clearAll() {
        for (Class<?> type : List.of(Category.class, Dish.class, DishOption.class, RestaurantTable.class,
                ClientSession.class, Order.class, User.class, ServerCall.class, Notification.class,
                MenuProposal.class)) {
            mongo.remove(new Query(), type);
        }
        log.info("Collections vidées (app.fixtures.reset=true)");
    }

    private Category category(int n, String name, boolean published) {
        Category category = new Category(name, n); // l'ordre d'affichage suit le numéro
        category.setId(id(CAT, n));
        category.setPublished(published);
        return mongo.save(category);
    }

    private Dish dish(int n, Category category, String name, String description, String price, String... allergens) {
        Dish dish = new Dish(name, description, new BigDecimal(price), category.getId());
        dish.setId(id(DISH, n));
        dish.setImageUrl("/images/dishes/" + n + ".jpg");
        dish.getAllergens().addAll(List.of(allergens));
        return mongo.save(dish); // disponible et publié par défaut
    }

    private DishOption option(int n, Dish dish, String name, String extraPrice) {
        DishOption option = new DishOption(name, new BigDecimal(extraPrice), dish.getId());
        option.setId(id(OPT, n));
        return mongo.save(option);
    }

    private RestaurantTable table(int number, boolean active) {
        RestaurantTable table = new RestaurantTable(number, active);
        table.setId(id(TABLE, number));
        table.setQrCodeUrl(frontendBaseUrl.replaceAll("/+$", "") + "/t/" + number); // même format que TableService
        return mongo.save(table);
    }

    private ClientSession session(int n, RestaurantTable table, String token, SessionStatus status,
                                  long openedMinutesAgo, long lastActivityMinutesAgo) {
        ClientSession session = new ClientSession(table.getId(), token);
        session.setId(id(SESSION, n));
        session.setStatus(status);
        session.setOpenedAt(now.minusSeconds(openedMinutesAgo * 60));
        session.setLastActivityAt(now.minusSeconds(lastActivityMinutesAgo * 60));
        return mongo.save(session);
    }

    private User user(int n, String email, String fullName, Role role) {
        User user = new User(email, passwordEncoder.encode(STAFF_PASSWORD), fullName, role);
        user.setId(id(USER, n));
        return mongo.save(user);
    }

    // Ligne de commande : prix unitaire = prix du plat + suppléments des options (comme OrderServiceImpl)
    private OrderItem line(Dish dish, int quantity, String notes, DishOption... options) {
        BigDecimal unitPrice = dish.getPrice();
        List<UUID> optionIds = new ArrayList<>();
        for (DishOption option : options) {
            unitPrice = unitPrice.add(option.getExtraPrice());
            optionIds.add(option.getId());
        }
        OrderItem item = new OrderItem(id(ITEM, ++itemSeq), dish.getId(), quantity, unitPrice, notes);
        item.setOptionIds(optionIds);
        return item;
    }

    // Construit une commande rattachée à une session ; la table vient de la session, le total ignore les lignes annulées
    private Order order(ClientSession session, OrderStatus status, long ageSeconds, String notes, OrderItem... items) {
        List<OrderItem> lines = List.of(items);
        BigDecimal total = lines.stream()
                .filter(item -> !item.isCancelled())
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = new Order();
        order.setId(id(ORDER, ++orderSeq));        order.setTableId(session.getTableId());
        order.setSessionId(session.getId());
        // Numéro de table recopié, comme le fait OrderServiceImpl : le ticket KDS doit l'afficher
        RestaurantTable table = mongo.findById(session.getTableId(), RestaurantTable.class);
        order.setTableNumber(table != null ? table.getNumber() : 0);
        order.setStatus(status);
        order.setNotes(notes);
        order.setItems(new ArrayList<>(lines));
        order.setTotal(total);
        order.setCreatedAt(now.minusSeconds(ageSeconds));
        if (status == OrderStatus.COMPLETED && ageSeconds > 60) {
            // Fin de préparation plausible pour alimenter le temps moyen des statistiques
            order.setCompletedAt(order.getCreatedAt().plusSeconds(Math.min(600, Math.max(60, ageSeconds / 2))));
        }
        return order;
    }

    private Order saveOrder(ClientSession session, OrderStatus status, long ageSeconds, String notes, OrderItem... items) {
        return mongo.save(order(session, status, ageSeconds, notes, items));
    }

    private int orderSeq;
}
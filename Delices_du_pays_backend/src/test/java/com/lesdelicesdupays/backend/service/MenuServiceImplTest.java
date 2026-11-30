package com.lesdelicesdupays.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

import com.lesdelicesdupays.backend.dto.request.AccompanimentRequest;
import com.lesdelicesdupays.backend.dto.request.CategoryRequest;
import com.lesdelicesdupays.backend.dto.request.DishOptionRequest;
import com.lesdelicesdupays.backend.dto.request.DishRequest;
import com.lesdelicesdupays.backend.dto.response.AccompanimentResponse;
import com.lesdelicesdupays.backend.dto.response.CategoryResponse;
import com.lesdelicesdupays.backend.dto.response.DishOptionResponse;
import com.lesdelicesdupays.backend.dto.response.DishResponse;
import com.lesdelicesdupays.backend.dto.response.MenuResponse;
import com.lesdelicesdupays.backend.dto.response.MenuSyncResponse;
import com.lesdelicesdupays.backend.enums.NotificationType;
import com.lesdelicesdupays.backend.exception.BusinessRuleException;
import com.lesdelicesdupays.backend.exception.DuplicateResourceException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.ResourceNotFoundException;
import com.lesdelicesdupays.backend.model.Accompaniment;
import com.lesdelicesdupays.backend.model.Category;
import com.lesdelicesdupays.backend.model.Dish;
import com.lesdelicesdupays.backend.model.DishOption;
import com.lesdelicesdupays.backend.repository.AccompanimentRepository;
import com.lesdelicesdupays.backend.repository.CategoryRepository;
import com.lesdelicesdupays.backend.repository.DishOptionRepository;
import com.lesdelicesdupays.backend.repository.DishRepository;
import com.lesdelicesdupays.backend.service.implementation.MenuServiceImpl;
import com.lesdelicesdupays.backend.service.interfaces.NotificationService;

/**
 * Tests des règles du menu : visibilité client, doublons, archivage et disponibilité.
 */
class MenuServiceImplTest {

    private CategoryRepository categoryRepository;
    private DishRepository dishRepository;
    private DishOptionRepository dishOptionRepository;
    private AccompanimentRepository accompanimentRepository;
    private NotificationService notificationService;
    private MenuServiceImpl service;

    @BeforeEach
    void setUp() {
        categoryRepository = mock(CategoryRepository.class);
        dishRepository = mock(DishRepository.class);
        dishOptionRepository = mock(DishOptionRepository.class);
        accompanimentRepository = mock(AccompanimentRepository.class);
        notificationService = mock(NotificationService.class);
        service = new MenuServiceImpl(categoryRepository, dishRepository, dishOptionRepository,
                accompanimentRepository, notificationService);
    }

    // ---------- Consultation client ----------

    @Test
    @DisplayName("Le menu client masque les plats indisponibles et les catégories vides")
    void menuClientFiltreLesPlatsIndisponibles() {
        Category category = new Category("Plats", 1);
        Dish visible = dish("Poulet DG", category.getId());
        Dish rupture = dish("Poisson braisé", category.getId());
        rupture.setAvailable(false);
        when(categoryRepository.findByPublishedTrueOrderByDisplayOrderAsc()).thenReturn(List.of(category));
        when(dishRepository.findByPublishedTrue()).thenReturn(List.of(visible, rupture));
        when(dishOptionRepository.findByDishIdInAndPublishedTrue(any())).thenReturn(List.of());

        MenuResponse menu = service.getPublishedMenu();

        assertEquals(1, menu.categories().size());
        assertEquals(1, menu.categories().get(0).dishes().size());
        assertEquals("Poulet DG", menu.categories().get(0).dishes().get(0).dish().name());
    }

    @Test
    @DisplayName("Un plat archivé est introuvable pour ses options")
    void optionsDUnPlatArchiveIntrouvables() {
        Dish dish = dish("Poulet DG", UUID.randomUUID());
        dish.setDeleted(true);
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));

        assertThrows(ResourceNotFoundException.class, () -> service.listOptions(dish.getId()));
    }

    // ---------- Catégories ----------

    @Test
    @DisplayName("Une catégorie est publiée par défaut à la création")
    void categoriePublieeParDefaut() {
        when(categoryRepository.findAll()).thenReturn(List.of());
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        CategoryResponse response = service.createCategory(new CategoryRequest("Entrées", 1, null));

        assertTrue(response.published());
        assertEquals("Entrées", response.name());
    }

    @Test
    @DisplayName("Un nom de catégorie déjà utilisé est refusé (409)")
    void doublonDeCategorieRefuse() {
        when(categoryRepository.findAll()).thenReturn(List.of(new Category("Entrées", 1)));

        assertThrows(DuplicateResourceException.class,
                () -> service.createCategory(new CategoryRequest(" entrées ", 2, null)));
    }

    @Test
    @DisplayName("Une catégorie contenant des plats ne peut pas être supprimée")
    void categorieNonVideNonSupprimable() {
        Category category = new Category("Plats", 1);
        when(categoryRepository.findById(category.getId())).thenReturn(Optional.of(category));
        when(dishRepository.existsByCategoryIdAndDeletedFalse(category.getId())).thenReturn(true);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.deleteCategory(category.getId()));
        assertEquals(ErrorCode.BUSINESS_RULE_VIOLATION, ex.getErrorCode());
        assertFalse(category.isDeleted());
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Une catégorie vide est archivée, jamais supprimée physiquement")
    void categorieVideArchivee() {
        Category category = new Category("Desserts", 4);
        when(categoryRepository.findById(category.getId())).thenReturn(Optional.of(category));
        when(dishRepository.existsByCategoryIdAndDeletedFalse(category.getId())).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        service.deleteCategory(category.getId());

        assertTrue(category.isDeleted());
        assertFalse(category.isPublished());
        verify(categoryRepository).save(category);
        verify(categoryRepository, never()).delete(any());
    }

    // ---------- Plats ----------

    @Test
    @DisplayName("Créer un plat dans une catégorie inconnue renvoie 404")
    void platDansCategorieInconnue() {
        UUID categoryId = UUID.randomUUID();
        when(categoryRepository.findById(categoryId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.createDish(dishRequest("Poulet DG", categoryId)));
    }

    @Test
    @DisplayName("Un plat en double dans la même catégorie est refusé (409)")
    void doublonDePlatRefuse() {
        Category category = new Category("Plats", 1);
        when(categoryRepository.findById(category.getId())).thenReturn(Optional.of(category));
        when(dishRepository.findByCategoryIdAndDeletedFalse(category.getId()))
                .thenReturn(List.of(dish("Poulet DG", category.getId())));

        assertThrows(DuplicateResourceException.class,
                () -> service.createDish(dishRequest("poulet dg", category.getId())));
    }

    @Test
    @DisplayName("Un plat déjà commandé est archivé au lieu d'être supprimé")
    void platDejaCommandeArchive() {
        Dish dish = dish("Poulet DG", UUID.randomUUID());
        DishOption option = new DishOption("Sans piment", BigDecimal.ZERO, dish.getId());
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));
        when(dishOptionRepository.findByDishIdAndDeletedFalse(dish.getId())).thenReturn(List.of(option));
        when(dishRepository.save(any(Dish.class))).thenAnswer(inv -> inv.getArgument(0));
        when(dishOptionRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        service.deleteDish(dish.getId());

        assertTrue(dish.isDeleted());
        assertFalse(dish.isPublished());
        assertTrue(option.isDeleted());
        assertFalse(option.isPublished());
        verify(dishRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Un plat jamais commandé est aussi archivé : la PWA doit recevoir un tombstone")
    void platJamaisCommandeArchive() {
        Dish dish = dish("Poulet DG", UUID.randomUUID());
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));
        when(dishOptionRepository.findByDishIdAndDeletedFalse(dish.getId())).thenReturn(List.of());
        when(dishRepository.save(any(Dish.class))).thenAnswer(inv -> inv.getArgument(0));
        when(dishOptionRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        service.deleteDish(dish.getId());

        assertTrue(dish.isDeleted());
        assertFalse(dish.isPublished());
        verify(dishRepository).save(dish);
        verify(dishRepository, never()).delete(any());
        verify(dishOptionRepository, never()).deleteAll(any());
    }

    // ---------- Options ----------

    @Test
    @DisplayName("Une option est gratuite et publiée par défaut")
    void optionGratuiteEtPublieeParDefaut() {
        Dish dish = dish("Poulet DG", UUID.randomUUID());
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));
        when(dishOptionRepository.findByDishIdAndDeletedFalse(dish.getId())).thenReturn(List.of());
        when(dishOptionRepository.save(any(DishOption.class))).thenAnswer(inv -> inv.getArgument(0));

        DishOptionResponse response = service.createOption(
                new DishOptionRequest(dish.getId(), "Sans piment", null, null));

        assertEquals(BigDecimal.ZERO, response.extraPrice());
        assertTrue(response.published());
    }

    @Test
    @DisplayName("Une option ne peut pas être déplacée vers un autre plat")
    void optionNonDeplacable() {
        DishOption option = new DishOption("Sans piment", BigDecimal.ZERO, UUID.randomUUID());
        when(dishOptionRepository.findById(option.getId())).thenReturn(Optional.of(option));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.updateOption(option.getId(),
                        new DishOptionRequest(UUID.randomUUID(), "Sans piment", null, null)));
        assertEquals(ErrorCode.BUSINESS_RULE_VIOLATION, ex.getErrorCode());
    }

    @Test
    @DisplayName("Une option supprimée est archivée, jamais supprimée physiquement")
    void optionSupprimeeArchivee() {
        DishOption option = new DishOption("Sans piment", BigDecimal.ZERO, UUID.randomUUID());
        when(dishOptionRepository.findById(option.getId())).thenReturn(Optional.of(option));
        when(dishOptionRepository.save(any(DishOption.class))).thenAnswer(inv -> inv.getArgument(0));

        service.deleteOption(option.getId());

        assertTrue(option.isDeleted());
        assertFalse(option.isPublished());
        verify(dishOptionRepository).save(option);
        verify(dishOptionRepository, never()).delete(any());
    }

    // ---------- Rupture en service ----------

    @Test
    @DisplayName("Le cuisinier peut marquer un plat indisponible")
    void platMarqueIndisponible() {
        Dish dish = dish("Poulet DG", UUID.randomUUID());
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));
        when(dishRepository.save(any(Dish.class))).thenAnswer(inv -> inv.getArgument(0));

        DishResponse response = service.markDishUnavailable(dish.getId());

        assertFalse(response.available());
        assertFalse(dish.isAvailable());
    }

    @Test
    @DisplayName("Une notification en échec ne fait pas échouer la modification du menu")
    void notificationEnEchecSansImpact() {
        when(categoryRepository.findAll()).thenReturn(List.of());
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new RuntimeException("WebSocket indisponible"))
                .when(notificationService).notifyRoles(anyList(), any(NotificationType.class), anyString());

        CategoryResponse response = service.createCategory(new CategoryRequest("Entrées", 1, null));

        assertNotNull(response);
        assertEquals("Entrées", response.name());
    }

    // ---------- Accompagnements partagés (DDP-67) ----------

    @Test
    @DisplayName("Un accompagnement est publié, disponible et gratuit par défaut à la création")
    void accompagnementPublieParDefaut() {
        when(accompanimentRepository.findByDeletedFalse()).thenReturn(List.of());
        when(accompanimentRepository.save(any(Accompaniment.class))).thenAnswer(inv -> inv.getArgument(0));

        AccompanimentResponse response = service.createAccompaniment(
                new AccompanimentRequest("Sans piment", null, null, null));

        assertEquals("Sans piment", response.name());
        assertEquals(BigDecimal.ZERO, response.extraPrice());
        assertTrue(response.available());
        assertTrue(response.published());
    }

    @Test
    @DisplayName("Un nom d'accompagnement déjà utilisé est refusé (409)")
    void doublonDAccompagnementRefuse() {
        Accompaniment existing = new Accompaniment("Sans piment", BigDecimal.ZERO);
        existing.setId(UUID.randomUUID());
        when(accompanimentRepository.findByDeletedFalse()).thenReturn(List.of(existing));

        assertThrows(DuplicateResourceException.class, () -> service.createAccompaniment(
                new AccompanimentRequest(" sans piment ", null, null, null)));
    }

    @Test
    @DisplayName("Supprimer un accompagnement l'archive au lieu de l'effacer")
    void accompagnementArchive() {
        Accompaniment accompaniment = new Accompaniment("Sauce moutarde", new BigDecimal("300"));
        accompaniment.setId(UUID.randomUUID());
        when(accompanimentRepository.findById(accompaniment.getId())).thenReturn(Optional.of(accompaniment));
        when(accompanimentRepository.save(any(Accompaniment.class))).thenAnswer(inv -> inv.getArgument(0));

        service.deleteAccompaniment(accompaniment.getId());

        assertTrue(accompaniment.isDeleted());
        assertFalse(accompaniment.isPublished());
        verify(accompanimentRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Associer un accompagnement inconnu à un plat renvoie 404")
    void accompagnementInconnuSurPlatRefuse() {
        Dish dish = dish("Poulet DG", UUID.randomUUID());
        UUID unknownId = UUID.randomUUID();
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));
        when(accompanimentRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.setDishAccompaniments(dish.getId(), List.of(unknownId)));
    }

    @Test
    @DisplayName("Associer un accompagnement actif à un plat l'enregistre")
    void accompagnementAssocieAuPlat() {
        Dish dish = dish("Poulet DG", UUID.randomUUID());
        Accompaniment accompaniment = new Accompaniment("Bâton de manioc", new BigDecimal("500"));
        accompaniment.setId(UUID.randomUUID());
        when(dishRepository.findById(dish.getId())).thenReturn(Optional.of(dish));
        when(accompanimentRepository.findById(accompaniment.getId())).thenReturn(Optional.of(accompaniment));
        when(dishRepository.save(any(Dish.class))).thenAnswer(inv -> inv.getArgument(0));

        service.setDishAccompaniments(dish.getId(), List.of(accompaniment.getId()));

        assertEquals(List.of(accompaniment.getId()), dish.getAccompanimentIds());
    }

    // ---------- Synchronisation hors-ligne ----------

    @Test
    @DisplayName("Une première synchronisation renvoie tout le menu publié")
    void syncSansDateRenvoieToutLeMenuPublie() {
        UUID categoryId = UUID.randomUUID();
        Category category = new Category("Plats", 1);
        Dish dish = dish("Poulet DG", categoryId);
        Accompaniment accompaniment = new Accompaniment("Sans piment", BigDecimal.ZERO);
        when(categoryRepository.findAll(any(Sort.class))).thenReturn(List.of(category));
        when(dishRepository.findAll(any(Sort.class))).thenReturn(List.of(dish));
        when(accompanimentRepository.findAll(any(Sort.class))).thenReturn(List.of(accompaniment));

        MenuSyncResponse response = service.syncPublishedMenu(null);

        assertEquals(1, response.categories().size());
        assertEquals(1, response.dishes().size());
        assertEquals(1, response.accompaniments().size());
        assertTrue(response.removedDishIds().isEmpty());
        assertTrue(response.removedAccompanimentIds().isEmpty());
        assertNotNull(response.serverTime());
        verify(categoryRepository, never()).findByUpdatedAtAfter(any());
    }

    @Test
    @DisplayName("Une synchronisation delta exclut les plats dépubliés ou archivés et les signale")
    void syncDeltaSignaleLesPlatsRetires() {
        Instant since = Instant.parse("2026-11-22T10:00:00Z");
        UUID categoryId = UUID.randomUUID();
        Dish visible = dish("Poulet DG", categoryId);
        Dish unpublished = dish("Brouillon", categoryId);
        unpublished.setPublished(false);
        Dish archived = dish("Ancien plat", categoryId);
        archived.setPublished(false);
        archived.setDeleted(true);
        when(categoryRepository.findByUpdatedAtAfter(since)).thenReturn(List.of());
        when(dishRepository.findByUpdatedAtAfter(since)).thenReturn(List.of(visible, unpublished, archived));
        when(accompanimentRepository.findByUpdatedAtAfter(since)).thenReturn(List.of());

        MenuSyncResponse response = service.syncPublishedMenu(since);

        assertEquals(List.of(visible.getId()), response.dishes().stream().map(DishResponse::id).toList());
        assertEquals(Set.of(unpublished.getId(), archived.getId()), Set.copyOf(response.removedDishIds()));
        verify(categoryRepository).findByUpdatedAtAfter(since);
    }

    @Test
    @DisplayName("Une catégorie ou un accompagnement dépublié ou archivé est signalé comme retiré")
    void syncDeltaSignaleCategoriesEtAccompagnementsRetires() {
        Instant since = Instant.parse("2026-11-22T10:00:00Z");
        Category hiddenCategory = new Category("Brouillon", 9);
        hiddenCategory.setPublished(false);
        Category archivedCategory = new Category("Ancienne catégorie", 10);
        archivedCategory.setPublished(false);
        archivedCategory.setDeleted(true);
        Accompaniment hiddenAccompaniment = new Accompaniment("Secret", BigDecimal.ZERO);
        hiddenAccompaniment.setPublished(false);
        Accompaniment archivedAccompaniment = new Accompaniment("Ancien accompagnement", BigDecimal.ZERO);
        archivedAccompaniment.setPublished(false);
        archivedAccompaniment.setDeleted(true);
        when(categoryRepository.findByUpdatedAtAfter(since))
                .thenReturn(List.of(hiddenCategory, archivedCategory));
        when(dishRepository.findByUpdatedAtAfter(since)).thenReturn(List.of());
        when(accompanimentRepository.findByUpdatedAtAfter(since))
                .thenReturn(List.of(hiddenAccompaniment, archivedAccompaniment));

        MenuSyncResponse response = service.syncPublishedMenu(since);

        assertTrue(response.categories().isEmpty());
        assertTrue(response.accompaniments().isEmpty());
        assertEquals(Set.of(hiddenCategory.getId(), archivedCategory.getId()),
                Set.copyOf(response.removedCategoryIds()));
        assertEquals(Set.of(hiddenAccompaniment.getId(), archivedAccompaniment.getId()),
                Set.copyOf(response.removedAccompanimentIds()));
    }

    // ---------- Outils ----------

    private static Dish dish(String name, UUID categoryId) {
        Dish dish = new Dish(name, null, new BigDecimal("5000"), categoryId);
        dish.setPublished(true);
        dish.setAvailable(true);
        return dish;
    }

    private static DishRequest dishRequest(String name, UUID categoryId) {
        return new DishRequest(name, null, new BigDecimal("5000"), null, null, categoryId, null, null, null);
    }
}

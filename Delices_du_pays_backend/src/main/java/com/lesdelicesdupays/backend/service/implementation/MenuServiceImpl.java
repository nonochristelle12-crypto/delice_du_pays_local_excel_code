package com.lesdelicesdupays.backend.service.implementation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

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
import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.exception.BusinessRuleException;
import com.lesdelicesdupays.backend.exception.DuplicateResourceException;
import com.lesdelicesdupays.backend.exception.ErrorCode;
import com.lesdelicesdupays.backend.exception.ResourceNotFoundException;
import com.lesdelicesdupays.backend.mapper.AccompanimentMapper;
import com.lesdelicesdupays.backend.mapper.CategoryMapper;
import com.lesdelicesdupays.backend.mapper.DishMapper;
import com.lesdelicesdupays.backend.mapper.DishOptionMapper;
import com.lesdelicesdupays.backend.model.Accompaniment;
import com.lesdelicesdupays.backend.model.Category;
import com.lesdelicesdupays.backend.model.Dish;
import com.lesdelicesdupays.backend.model.DishOption;
import com.lesdelicesdupays.backend.repository.AccompanimentRepository;
import com.lesdelicesdupays.backend.repository.CategoryRepository;
import com.lesdelicesdupays.backend.repository.DishOptionRepository;
import com.lesdelicesdupays.backend.repository.DishRepository;
import com.lesdelicesdupays.backend.service.interfaces.MenuService;
import com.lesdelicesdupays.backend.service.interfaces.NotificationService;

/**
 * Consultation et gestion du menu (catégories, plats, options historiques, accompagnements partagés).
 */
@Service
public class MenuServiceImpl implements MenuService {

    private static final Logger log = LoggerFactory.getLogger(MenuServiceImpl.class);

    private final CategoryRepository categoryRepository;
    private final DishRepository dishRepository;
    private final DishOptionRepository dishOptionRepository;
    private final AccompanimentRepository accompanimentRepository;
    private final NotificationService notificationService;

    public MenuServiceImpl(CategoryRepository categoryRepository, DishRepository dishRepository,
                           DishOptionRepository dishOptionRepository,
                           AccompanimentRepository accompanimentRepository,
                           NotificationService notificationService) {
        this.categoryRepository = categoryRepository;
        this.dishRepository = dishRepository;
        this.dishOptionRepository = dishOptionRepository;
        this.accompanimentRepository = accompanimentRepository;
        this.notificationService = notificationService;
    }

    // ---------- Consultation client ----------

    @Override
    public MenuResponse getPublishedMenu() {
        List<Category> categories = categoryRepository.findByPublishedTrueOrderByDisplayOrderAsc().stream()
                .filter(category -> !category.isDeleted()) // une catégorie archivée ne réapparaît jamais
                .toList();
        List<Dish> dishes = dishRepository.findByPublishedTrue().stream()
                .filter(dish -> !dish.isDeleted()) // ceinture et bretelles : archivé => published=false
                .filter(Dish::isAvailable) // un plat indisponible disparaît du menu client
                .sorted(Comparator.comparing(Dish::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        // Tous les accompagnements publiés et disponibles, indexés par identifiant : le plat ne stocke que leurs ids
        Map<UUID, Accompaniment> accompanimentsById = accompanimentRepository.findByDeletedFalse().stream()
                .filter(Accompaniment::isPublished)
                .filter(Accompaniment::isAvailable) // un accompagnement en rupture disparaît du menu client
                .collect(Collectors.toMap(Accompaniment::getId, accompaniment -> accompaniment));
        Map<UUID, List<Dish>> dishesByCategory = dishes.stream()
                .collect(Collectors.groupingBy(Dish::getCategoryId));

        List<MenuResponse.MenuCategory> menu = new ArrayList<>();
        for (Category category : categories) {
            List<Dish> categoryDishes = dishesByCategory.getOrDefault(category.getId(), List.of());
            if (categoryDishes.isEmpty()) {
                continue; // une catégorie sans plat visible n'est pas affichée
            }
            List<MenuResponse.MenuDish> menuDishes = categoryDishes.stream()
                    .map(dish -> new MenuResponse.MenuDish(
                            DishMapper.toResponse(dish),
                            dish.getAccompanimentIds().stream()
                                    .map(accompanimentsById::get)
                                    .filter(Objects::nonNull) // ignore les accompagnements archivés/dépubliés/indisponibles
                                    .map(AccompanimentMapper::toResponse)
                                    .toList()))
                    .toList();
            menu.add(new MenuResponse.MenuCategory(CategoryMapper.toResponse(category), menuDishes));
        }
        return new MenuResponse(menu);
    }

    @Override
    public List<CategoryResponse> listPublishedCategories() {
        return CategoryMapper.toResponseList(
                categoryRepository.findByPublishedTrueOrderByDisplayOrderAsc().stream()
                        .filter(category -> !category.isDeleted())
                        .toList());
    }

    @Override
    public List<DishResponse> listPublishedDishes(UUID categoryId) {
        return DishMapper.toResponseList(
                dishRepository.findByPublishedTrueAndCategoryId(categoryId).stream()
                        .filter(dish -> !dish.isDeleted())
                        .filter(Dish::isAvailable)
                        .toList());
    }

    @Override
    public MenuSyncResponse syncPublishedMenu(Instant since) {
        List<Category> categories = (since == null)
                ? categoryRepository.findAll(Sort.by("displayOrder"))
                : categoryRepository.findByUpdatedAtAfter(since);
        List<Dish> dishes = (since == null)
                ? dishRepository.findAll(Sort.by("name"))
                : dishRepository.findByUpdatedAtAfter(since);
        List<Accompaniment> accompaniments = (since == null)
                ? accompanimentRepository.findAll(Sort.by("name"))
                : accompanimentRepository.findByUpdatedAtAfter(since);

        List<Category> visibleCategories = categories.stream()
                .filter(category -> category.isPublished() && !category.isDeleted())
                .toList();
        List<Dish> visibleDishes = dishes.stream()
                .filter(dish -> dish.isPublished() && !dish.isDeleted())
                .toList();
        List<Accompaniment> visibleAccompaniments = accompaniments.stream()
                .filter(accompaniment -> accompaniment.isPublished() && !accompaniment.isDeleted())
                .toList();

        return new MenuSyncResponse(
                Instant.now(), // horodatage serveur : le client ne se fie pas à son horloge
                CategoryMapper.toResponseList(visibleCategories),
                DishMapper.toResponseList(visibleDishes),
                AccompanimentMapper.toResponseList(visibleAccompaniments),
                categories.stream()
                        .filter(category -> !category.isPublished() || category.isDeleted())
                        .map(Category::getId)
                        .toList(),
                dishes.stream()
                        .filter(dish -> !dish.isPublished() || dish.isDeleted())
                        .map(Dish::getId)
                        .toList(),
                accompaniments.stream()
                        .filter(accompaniment -> !accompaniment.isPublished() || accompaniment.isDeleted())
                        .map(Accompaniment::getId)
                        .toList());
    }

    // ---------- Consultation personnel ----------

    @Override
    public List<CategoryResponse> listCategories() {
        return CategoryMapper.toResponseList(categoryRepository.findAll(Sort.by("displayOrder")).stream()
                .filter(category -> !category.isDeleted()) // l'admin ne voit pas les archives
                .toList());
    }

    @Override
    public List<DishResponse> listDishes(UUID categoryId) {
        List<Dish> dishes = (categoryId == null)
                ? dishRepository.findByDeletedFalse() // toute la carte
                : dishRepository.findByCategoryIdAndDeletedFalse(categoryId);
        return DishMapper.toResponseList(dishes);
    }

    @Override
    public List<DishOptionResponse> listOptions(UUID dishId) {
        requireActiveDish(dishId); // 404 si le plat n'existe pas ou est archivé
        return DishOptionMapper.toResponseList(dishOptionRepository.findByDishIdAndDeletedFalse(dishId));
    }

    // ---------- Admin : catégories ----------

    @Override
    public CategoryResponse createCategory(CategoryRequest request) {
        String name = request.name().trim();
        ensureCategoryNameFree(name, null);
        Category category = new Category(name, request.displayOrder());
        category.setPublished(request.published() == null || request.published()); // publiée par défaut
        Category saved = categoryRepository.save(category);
        notifyMenuUpdated("La catégorie « " + saved.getName() + " » a été ajoutée au menu.");
        return CategoryMapper.toResponse(saved);
    }

    @Override
    public CategoryResponse updateCategory(UUID categoryId, CategoryRequest request) {
        Category category = requireCategory(categoryId);
        String name = request.name().trim();
        ensureCategoryNameFree(name, categoryId);
        category.setName(name);
        category.setDisplayOrder(request.displayOrder());
        if (request.published() != null) {
            category.setPublished(request.published());
        }
        Category saved = categoryRepository.save(category);
        notifyMenuUpdated("La catégorie « " + saved.getName() + " » a été modifiée.");
        return CategoryMapper.toResponse(saved);
    }

    @Override
    public void deleteCategory(UUID categoryId) {
        Category category = requireCategory(categoryId);
        if (dishRepository.existsByCategoryIdAndDeletedFalse(categoryId)) {
            throw new BusinessRuleException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Cette catégorie contient encore des plats : supprimez-les ou dépubliez la catégorie.");
        }
        // Suppression logique : la PWA doit recevoir un tombstone pour retirer la catégorie de son cache
        category.setDeleted(true);
        category.setPublished(false);
        categoryRepository.save(category);
        notifyMenuUpdated("La catégorie « " + category.getName() + " » a été supprimée.");
    }

    // ---------- Admin : plats ----------

    @Override
    public DishResponse createDish(DishRequest request) {
        requireCategory(request.categoryId()); // 404 si la catégorie n'existe pas
        String name = request.name().trim();
        ensureDishNameFree(name, request.categoryId(), null);
        Dish dish = new Dish(name, cleanText(request.description()), request.price(), request.categoryId());
        applyDishDetails(dish, request);
        applyAccompaniments(dish, request.accompanimentIds());
        dish.setAvailable(request.available() == null || request.available());
        dish.setPublished(request.published() == null || request.published());
        Dish saved = dishRepository.save(dish);
        notifyMenuUpdated("Le plat « " + saved.getName() + " » a été ajouté au menu.");
        return DishMapper.toResponse(saved);
    }

    @Override
    public DishResponse updateDish(UUID dishId, DishRequest request) {
        Dish dish = requireActiveDish(dishId);
        if (!dish.getCategoryId().equals(request.categoryId())) {
            requireCategory(request.categoryId()); // changement de catégorie : la nouvelle doit exister
        }
        String name = request.name().trim();
        ensureDishNameFree(name, request.categoryId(), dishId);
        dish.setName(name);
        dish.setDescription(cleanText(request.description()));
        dish.setPrice(request.price());
        dish.setCategoryId(request.categoryId());
        applyDishDetails(dish, request);
        applyAccompaniments(dish, request.accompanimentIds());
        if (request.available() != null) {
            dish.setAvailable(request.available());
        }
        if (request.published() != null) {
            dish.setPublished(request.published());
        }
        Dish saved = dishRepository.save(dish);
        notifyMenuUpdated("Le plat « " + saved.getName() + " » a été modifié.");
        return DishMapper.toResponse(saved);
    }

    @Override
    public void deleteDish(UUID dishId) {
        Dish dish = requireActiveDish(dishId);
        // Suppression logique systématique : même jamais commandé, le plat doit laisser un tombstone
        // pour que la PWA retire son entrée du cache hors-ligne.
        dish.setDeleted(true);
        dish.setPublished(false);
        dishRepository.save(dish);
        List<DishOption> options = dishOptionRepository.findByDishIdAndDeletedFalse(dishId);
        options.forEach(option -> {
            option.setDeleted(true);
            option.setPublished(false);
        });
        dishOptionRepository.saveAll(options);
        notifyMenuUpdated("Le plat « " + dish.getName() + " » a été retiré du menu.");
    }

    // ---------- Admin : options ----------

    @Override
    public DishOptionResponse createOption(DishOptionRequest request) {
        requireActiveDish(request.dishId());
        String name = request.name().trim();
        ensureOptionNameFree(name, request.dishId(), null);
        DishOption option = new DishOption(name,
                request.extraPrice() == null ? BigDecimal.ZERO : request.extraPrice(), // supplément gratuit par défaut
                request.dishId());
        option.setPublished(request.published() == null || request.published());
        DishOption saved = dishOptionRepository.save(option);
        notifyMenuUpdated("Une option a été ajoutée au plat concerné : « " + saved.getName() + " ».");
        return DishOptionMapper.toResponse(saved);
    }

    @Override
    public DishOptionResponse updateOption(UUID optionId, DishOptionRequest request) {
        DishOption option = requireActiveOption(optionId);
        if (!option.getDishId().equals(request.dishId())) {
            throw new BusinessRuleException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Une option ne peut pas être déplacée vers un autre plat.");
        }
        String name = request.name().trim();
        ensureOptionNameFree(name, option.getDishId(), optionId);
        option.setName(name);
        if (request.extraPrice() != null) {
            option.setExtraPrice(request.extraPrice());
        }
        if (request.published() != null) {
            option.setPublished(request.published());
        }
        DishOption saved = dishOptionRepository.save(option);
        notifyMenuUpdated("L'option « " + saved.getName() + " » a été modifiée.");
        return DishOptionMapper.toResponse(saved);
    }

    @Override
    public void deleteOption(UUID optionId) {
        DishOption option = requireActiveOption(optionId);
        // Suppression logique : l'option doit disparaître du menu et laisser un tombstone pour la PWA
        option.setDeleted(true);
        option.setPublished(false);
        dishOptionRepository.save(option);
        notifyMenuUpdated("L'option « " + option.getName() + " » a été retirée.");
    }

    // ---------- Accompagnements partagés (DDP-67) ----------

    @Override
    public List<AccompanimentResponse> listAccompaniments() {
        return AccompanimentMapper.toResponseList(accompanimentRepository.findByDeletedFalse());
    }

    @Override
    public AccompanimentResponse createAccompaniment(AccompanimentRequest request) {
        String name = request.name().trim();
        ensureAccompanimentNameFree(name, null);
        Accompaniment accompaniment = new Accompaniment(name,
                request.extraPrice() == null ? BigDecimal.ZERO : request.extraPrice()); // supplément gratuit par défaut
        accompaniment.setAvailable(request.available() == null || request.available());
        accompaniment.setPublished(request.published() == null || request.published());
        Accompaniment saved = accompanimentRepository.save(accompaniment);
        notifyMenuUpdated("L'accompagnement « " + saved.getName() + " » a été ajouté.");
        return AccompanimentMapper.toResponse(saved);
    }

    @Override
    public AccompanimentResponse updateAccompaniment(UUID accompanimentId, AccompanimentRequest request) {
        Accompaniment accompaniment = requireActiveAccompaniment(accompanimentId);
        String name = request.name().trim();
        ensureAccompanimentNameFree(name, accompanimentId);
        accompaniment.setName(name);
        if (request.extraPrice() != null) {
            accompaniment.setExtraPrice(request.extraPrice());
        }
        if (request.available() != null) {
            accompaniment.setAvailable(request.available());
        }
        if (request.published() != null) {
            accompaniment.setPublished(request.published());
        }
        Accompaniment saved = accompanimentRepository.save(accompaniment);
        notifyMenuUpdated("L'accompagnement « " + saved.getName() + " » a été modifié.");
        return AccompanimentMapper.toResponse(saved);
    }

    @Override
    public void deleteAccompaniment(UUID accompanimentId) {
        Accompaniment accompaniment = requireActiveAccompaniment(accompanimentId);
        // Suppression logique : il disparaît du menu et laisse un tombstone pour la PWA hors-ligne
        accompaniment.setDeleted(true);
        accompaniment.setPublished(false);
        accompanimentRepository.save(accompaniment);
        notifyMenuUpdated("L'accompagnement « " + accompaniment.getName() + " » a été retiré.");
    }

    @Override
    public DishResponse setDishAccompaniments(UUID dishId, List<UUID> accompanimentIds) {
        Dish dish = requireActiveDish(dishId);
        applyAccompaniments(dish, accompanimentIds == null ? List.of() : accompanimentIds);
        Dish saved = dishRepository.save(dish);
        notifyMenuUpdated("Les accompagnements du plat « " + saved.getName() + " » ont été mis à jour.");
        return DishMapper.toResponse(saved);
    }

    // ---------- Cuisinier : rupture en service ----------

    @Override
    public DishResponse markDishUnavailable(UUID dishId) {
        return setAvailability(dishId, false);
    }

    @Override
    public DishResponse markDishAvailable(UUID dishId) {
        return setAvailability(dishId, true);
    }

    private DishResponse setAvailability(UUID dishId, boolean available) {
        Dish dish = requireActiveDish(dishId);
        dish.setAvailable(available);
        Dish saved = dishRepository.save(dish);
        notifyMenuUpdated("Le plat « " + saved.getName() + (available ? " » est de nouveau disponible." : " » est indisponible."));
        return DishMapper.toResponse(saved);
    }

    // ---------- Outils internes ----------

    private Category requireCategory(UUID categoryId) {
        return categoryRepository.findById(categoryId)
                .filter(category -> !category.isDeleted()) // une catégorie archivée est introuvable
                .orElseThrow(() -> new ResourceNotFoundException("Catégorie", categoryId));
    }

    // Un plat archivé est introuvable
    private Dish requireActiveDish(UUID dishId) {
        return dishRepository.findById(dishId)
                .filter(dish -> !dish.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Plat", dishId));
    }

    private DishOption requireActiveOption(UUID optionId) {
        return dishOptionRepository.findById(optionId)
                .filter(option -> !option.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Option", optionId));
    }

    // Un accompagnement archivé est introuvable
    private Accompaniment requireActiveAccompaniment(UUID accompanimentId) {
        return accompanimentRepository.findById(accompanimentId)
                .filter(accompaniment -> !accompaniment.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Accompagnement", accompanimentId));
    }

    // Image et allergènes, communs à la création et à la modification
    private void applyDishDetails(Dish dish, DishRequest request) {
        dish.setImageUrl(cleanText(request.imageUrl()));
        dish.setAllergens(request.allergens() == null ? new ArrayList<>() : new ArrayList<>(request.allergens()));
    }

    // Accompagnements d'un plat : null = inchangé ; sinon la liste est remplacée (doublons ignorés, ids validés)
    private void applyAccompaniments(Dish dish, List<UUID> accompanimentIds) {
        if (accompanimentIds == null) {
            return; // création sans accompagnements ou modification qui n'y touche pas
        }
        List<UUID> distinct = accompanimentIds.stream().distinct().toList();
        distinct.forEach(this::requireActiveAccompaniment); // 404 si un accompagnement est inconnu ou archivé
        dish.setAccompanimentIds(new ArrayList<>(distinct));
    }

    // Les contrôles de doublon ignorent les éléments archivés ; currentId = élément en cours de modification (ignoré)
    private void ensureCategoryNameFree(String name, UUID currentId) {
        boolean taken = categoryRepository.findAll().stream()
                .filter(category -> !category.isDeleted()) // un nom libéré par une archive peut être réutilisé
                .anyMatch(category -> !category.getId().equals(currentId) && category.getName().equalsIgnoreCase(name));
        if (taken) {
            throw new DuplicateResourceException("Une catégorie « " + name + " » existe déjà.");
        }
    }

    private void ensureDishNameFree(String name, UUID categoryId, UUID currentId) {
        boolean taken = dishRepository.findByCategoryIdAndDeletedFalse(categoryId).stream()
                .anyMatch(dish -> !dish.getId().equals(currentId) && dish.getName().equalsIgnoreCase(name));
        if (taken) {
            throw new DuplicateResourceException("Un plat « " + name + " » existe déjà dans cette catégorie.");
        }
    }

    private void ensureOptionNameFree(String name, UUID dishId, UUID currentId) {
        boolean taken = dishOptionRepository.findByDishIdAndDeletedFalse(dishId).stream()
                .anyMatch(option -> !option.getId().equals(currentId) && option.getName().equalsIgnoreCase(name));
        if (taken) {
            throw new DuplicateResourceException("Une option « " + name + " » existe déjà pour ce plat.");
        }
    }

    // Le nom d'un accompagnement est unique parmi les accompagnements non archivés
    private void ensureAccompanimentNameFree(String name, UUID currentId) {
        boolean taken = accompanimentRepository.findByDeletedFalse().stream()
                .anyMatch(accompaniment -> !accompaniment.getId().equals(currentId)
                        && accompaniment.getName().equalsIgnoreCase(name));
        if (taken) {
            throw new DuplicateResourceException("Un accompagnement « " + name + " » existe déjà.");
        }
    }

    private static String cleanText(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    // Une notification ne doit jamais faire échouer la modification du menu, déjà enregistrée
    private void notifyMenuUpdated(String message) {
        try {
            notificationService.notifyRoles(List.of(Role.SERVER, Role.COOK), NotificationType.MENU_UPDATED, message);
        } catch (RuntimeException e) {
            log.warn("Échec de l'envoi de la notification de mise à jour du menu", e);
        }
    }
}
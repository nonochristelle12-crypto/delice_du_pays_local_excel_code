package com.lesdelicesdupays.backend.service.interfaces;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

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

/**
 * Contrat de gestion du menu : consultation (client et personnel), CRUD direct par l'admin, rupture signalée par le cuisinier.
 * Les modifications du cuisinier passent par MenuProposalService, qui applique ensuite les changements approuvés via les méthodes de ce contrat.
 * Politique de suppression : catégorie supprimée si vide ; plat et option supprimés si jamais commandés, sinon archivés (deleted = true, published = false).
 */
public interface MenuService {

    // ---------- Consultation client (uniquement le contenu publié) ----------

    /**
     * Menu complet visible par le client : catégories, plats et options publiés, non archivés.
     */
    MenuResponse getPublishedMenu();

    /**
     * Catégories publiées, triées par ordre d'affichage (entrée pour le filtre du menu côté client).
     */
    List<CategoryResponse> listPublishedCategories();

    /**
     * Plats publiés d'une catégorie (filtre du menu).
     */
    List<DishResponse> listPublishedDishes(UUID categoryId);

    /**
     * Delta de synchronisation hors-ligne du menu publié.
     * <p>
     * Sans {@code since}, renvoie tout le menu publié (première synchronisation).
     * Avec {@code since}, renvoie seulement les éléments publiés modifiés depuis cette date,
     * plus les identifiants des éléments devenus invisibles (dépubliés ou archivés).
     *
     * @param since date de la dernière synchronisation réussie, ou {@code null}
     */
    MenuSyncResponse syncPublishedMenu(Instant since);

    // ---------- Consultation personnel (publié ou non, jamais les archivés) ----------

    List<CategoryResponse> listCategories();

    List<DishResponse> listDishes(UUID categoryId);

    List<DishOptionResponse> listOptions(UUID dishId);

    // ---------- Admin : catégories ----------

    /** Crée une catégorie (publiée par défaut). */
    CategoryResponse createCategory(CategoryRequest request);

    /** Modifie une catégorie. Erreur : RESOURCE_NOT_FOUND. */
    CategoryResponse updateCategory(UUID categoryId, CategoryRequest request);

    /**
     * Supprime définitivement une catégorie sans plat.
     * Erreur : BUSINESS_RULE_VIOLATION si elle contient encore des plats : le message invite à les supprimer ou à dépublier la catégorie.
     */
    void deleteCategory(UUID categoryId);

    // ---------- Admin : plats ----------

    /** Crée un plat. Erreur : RESOURCE_NOT_FOUND si la catégorie n'existe pas. */
    DishResponse createDish(DishRequest request);

    /** Modifie un plat (un plat archivé est introuvable). */
    DishResponse updateDish(UUID dishId, DishRequest request);

    /**
     * Supprime un plat : définitivement s'il n'a jamais été commandé, sinon archivé (disparaît du menu et des listes, reste dans l'historique).
     * Ses options suivent le même sort.
     */
    void deleteDish(UUID dishId);

    // ---------- Admin : options ----------

    /** Crée une option. Erreur : RESOURCE_NOT_FOUND si le plat n'existe pas. */
    DishOptionResponse createOption(DishOptionRequest request);

    /** Modifie une option. */
    DishOptionResponse updateOption(UUID optionId, DishOptionRequest request);

    /** Supprime une option : définitivement si jamais choisie, sinon archivée. */
    void deleteOption(UUID optionId);

    // ---------- Accompagnements partagés (DDP-67 : gestion directe par le cuisinier, sans proposition) ----------

    /**
     * Tous les accompagnements non archivés (gestion et consultation personnel).
     */
    List<AccompanimentResponse> listAccompaniments();

    /**
     * Crée un accompagnement partagé (prix unique, réutilisable par plusieurs plats).
     * Erreur : 409 si un accompagnement actif porte déjà ce nom.
     */
    AccompanimentResponse createAccompaniment(AccompanimentRequest request);

    /** Modifie un accompagnement (nom, prix, disponibilité, publication). Un accompagnement archivé est introuvable. */
    AccompanimentResponse updateAccompaniment(UUID accompanimentId, AccompanimentRequest request);

    /** Supprime un accompagnement : suppression logique (archivage), il disparaît partout et laisse un tombstone. */
    void deleteAccompaniment(UUID accompanimentId);

    /**
     * Remplace la liste des accompagnements associés à un plat.
     * Erreur : RESOURCE_NOT_FOUND si le plat ou l'un des accompagnements n'existe pas ou est archivé.
     */
    DishResponse setDishAccompaniments(UUID dishId, List<UUID> accompanimentIds);

    // ---------- Cuisinier : rupture en service (sans validation de l'admin) ----------

    /** Marque un plat indisponible et notifie serveurs et cuisiniers (MENU_UPDATED). */
    DishResponse markDishUnavailable(UUID dishId);

    /** Remet un plat disponible et notifie serveurs et cuisiniers (MENU_UPDATED). */
    DishResponse markDishAvailable(UUID dishId);
}
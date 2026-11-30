package com.lesdelicesdupays.backend.migration;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.lesdelicesdupays.backend.model.Accompaniment;
import com.lesdelicesdupays.backend.model.Dish;
import com.lesdelicesdupays.backend.model.DishOption;
import com.lesdelicesdupays.backend.repository.AccompanimentRepository;
import com.lesdelicesdupays.backend.repository.DishOptionRepository;
import com.lesdelicesdupays.backend.repository.DishRepository;

/**
 * Migration DDP-67 : convertit les anciennes options ({@link DishOption}, propres à un plat)
 * en accompagnements partagés ({@link Accompaniment}).
 * <p>
 * Regroupement par nom (insensible à la casse) : les options de même nom et de même prix sur
 * plusieurs plats donnent un accompagnement unique, associé à tous ces plats. Le prix unique
 * retenu est celui de la première option rencontrée ; un écart de prix est signalé dans les logs.
 * <p>
 * Ne fait rien si des accompagnements existent déjà (idempotence). Activée uniquement avec
 * {@code app.migration.accompaniments.enabled=true} ; les options ne sont pas supprimées :
 * les commandes historiques restent lisibles.
 */
@Component
@ConditionalOnProperty(name = "app.migration.accompaniments.enabled", havingValue = "true")
public class AccompanimentMigration implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AccompanimentMigration.class);

    private final DishOptionRepository dishOptionRepository;
    private final DishRepository dishRepository;
    private final AccompanimentRepository accompanimentRepository;

    public AccompanimentMigration(DishOptionRepository dishOptionRepository,
                                  DishRepository dishRepository,
                                  AccompanimentRepository accompanimentRepository) {
        this.dishOptionRepository = dishOptionRepository;
        this.dishRepository = dishRepository;
        this.accompanimentRepository = accompanimentRepository;
    }

    @Override
    public void run(String... args) {
        if (accompanimentRepository.count() > 0) {
            log.info("Migration des accompagnements ignorée : des accompagnements existent déjà.");
            return;
        }
        List<DishOption> options = dishOptionRepository.findAll().stream()
                .filter(option -> !option.isDeleted())
                .filter(option -> option.getName() != null && !option.getName().isBlank())
                .toList();
        if (options.isEmpty()) {
            log.info("Migration des accompagnements : aucune option à migrer.");
            return;
        }

        // 1. Un accompagnement partagé par nom (prix unique) ; on mémorise pour chaque option la clé de regroupement
        Map<String, Accompaniment> byName = new LinkedHashMap<>();
        Map<UUID, String> keyByOptionId = new HashMap<>();
        for (DishOption option : options) {
            String key = option.getName().trim().toLowerCase(Locale.ROOT);
            keyByOptionId.put(option.getId(), key);
            Accompaniment accompaniment = byName.get(key);
            BigDecimal price = option.getExtraPrice() == null ? BigDecimal.ZERO : option.getExtraPrice();
            if (accompaniment == null) {
                accompaniment = new Accompaniment(option.getName().trim(), price);
                accompaniment.setAvailable(true);
                accompaniment.setPublished(option.isPublished());
                byName.put(key, accompaniment);
            } else {
                if (accompaniment.getExtraPrice().compareTo(price) != 0) {
                    log.warn("Options « {} » migrées avec des prix différents ({} et {}) : prix unique {} retenu.",
                            accompaniment.getName(), accompaniment.getExtraPrice(), price, accompaniment.getExtraPrice());
                }
                // Un accompagnement reste publié si au moins une des options l'était
                accompaniment.setPublished(accompaniment.isPublished() || option.isPublished());
            }
        }
        List<Accompaniment> saved = accompanimentRepository.saveAll(new ArrayList<>(byName.values()));
        Map<String, UUID> idByName = new HashMap<>();
        saved.forEach(accompaniment -> idByName.put(accompaniment.getName().trim().toLowerCase(Locale.ROOT), accompaniment.getId()));

        // 2. Chaque plat reçoit les identifiants des accompagnements issus de ses (anciennes) options
        Map<UUID, List<UUID>> accompanimentIdsByDish = new LinkedHashMap<>();
        for (DishOption option : options) {
            if (option.getDishId() == null) {
                continue;
            }
            UUID accompanimentId = idByName.get(keyByOptionId.get(option.getId()));
            if (accompanimentId == null) {
                continue;
            }
            List<UUID> ids = accompanimentIdsByDish.computeIfAbsent(option.getDishId(), key -> new ArrayList<>());
            if (!ids.contains(accompanimentId)) {
                ids.add(accompanimentId);
            }
        }

        int linkedDishes = 0;
        for (Map.Entry<UUID, List<UUID>> entry : accompanimentIdsByDish.entrySet()) {
            Dish dish = dishRepository.findById(entry.getKey()).orElse(null);
            if (dish == null) {
                continue;
            }
            dish.setAccompanimentIds(new ArrayList<>(entry.getValue()));
            dishRepository.save(dish);
            linkedDishes++;
        }

        log.info("Migration des accompagnements terminée : {} accompagnements créés, {} plats mis à jour.",
                saved.size(), linkedDishes);
    }
}

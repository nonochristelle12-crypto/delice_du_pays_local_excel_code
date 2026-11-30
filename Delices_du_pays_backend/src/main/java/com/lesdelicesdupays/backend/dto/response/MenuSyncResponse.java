package com.lesdelicesdupays.backend.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Delta de synchronisation du menu publié pour la PWA hors-ligne.
 * <p>
 * Le client envoie la date de sa dernière synchronisation réussie ; le serveur renvoie uniquement
 * les éléments publiés modifiés depuis. Sans date, le serveur renvoie tout le menu publié
 * (première synchronisation).
 * <p>
 * Les éléments qui ne doivent plus apparaître côté client (dépubliés ou archivés) sont signalés
 * dans les listes {@code removed*} : la PWA peut ainsi nettoyer son cache sans deviner, et le
 * serveur ne divulgue jamais un plat ou une option non publiés.
 */
public record MenuSyncResponse(
        Instant serverTime,                 // À conserver par le client pour la prochaine synchro
        List<CategoryResponse> categories,  // Catégories publiées créées ou modifiées
        List<DishResponse> dishes,          // Plats publiés et non archivés créés ou modifiés
        List<AccompanimentResponse> accompaniments, // Accompagnements publiés et non archivés créés ou modifiés (DDP-67)
        List<UUID> removedCategoryIds,      // Catégories devenues invisibles (dépubliées)
        List<UUID> removedDishIds,          // Plats archivés ou dépubliés
        List<UUID> removedAccompanimentIds  // Accompagnements archivés ou dépubliés
) {
}

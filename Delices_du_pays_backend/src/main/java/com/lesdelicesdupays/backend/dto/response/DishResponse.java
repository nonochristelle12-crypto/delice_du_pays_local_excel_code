package com.lesdelicesdupays.backend.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * DTO de réponse pour un plat du menu.
 * Expose id et updatedAt (synchronisation future) ; n'expose PAS synced (donnée interne serveur).
 */
public record DishResponse(
    UUID id,                    // Identifiant unique du plat
    String name,                // Nom du plat (ex : "Poulet DG")
    String description,         // Description affichée au client
    BigDecimal price,           // Prix en XAF
    String imageUrl,            // Adresse de la photo du plat
    List<String> allergens,     // Liste des allergènes (ex : "arachides", "gluten")
    boolean available,          // Disponible en service si true
    boolean published,          // Visible par les clients si true
    UUID categoryId,            // Identifiant de la catégorie à laquelle le plat appartient
    Instant updatedAt           // Date de dernière modification (pour synchronisation offline)
) {
}
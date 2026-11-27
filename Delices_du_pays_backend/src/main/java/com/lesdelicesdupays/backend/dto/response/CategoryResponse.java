package com.lesdelicesdupays.backend.dto.response;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO de réponse pour une catégorie du menu.
 * Expose id et updatedAt (utiles pour la synchronisation future) ; n'expose PAS synced (donnée interne serveur).
 */
public record CategoryResponse(
    UUID id,                    // Identifiant unique de la catégorie
    String name,                // Nom de la catégorie (ex : "Entrées")
    int displayOrder,           // Ordre d'affichage dans le menu
    boolean published,          // Visible par les clients si true
    Instant updatedAt           // Date de dernière modification (pour synchronisation offline)
) {
}
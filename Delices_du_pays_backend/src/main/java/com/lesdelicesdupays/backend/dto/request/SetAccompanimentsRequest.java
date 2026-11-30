package com.lesdelicesdupays.backend.dto.request;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Size;

/**
 * Corps de la requête d'association des accompagnements d'un plat.
 * <p>
 * Remplace la liste courante du plat : {@code null} ou vide retire tous les accompagnements.
 */
public record SetAccompanimentsRequest(
        @Size(max = 50, message = "Trop d'accompagnements pour un plat.")
        List<UUID> accompanimentIds // Accompagnements associés au plat (chacun doit exister et ne pas être archivé)
) {
}

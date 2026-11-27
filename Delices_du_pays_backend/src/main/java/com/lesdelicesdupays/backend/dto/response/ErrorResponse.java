package com.lesdelicesdupays.backend.dto.response;

import java.time.Instant;
import java.util.List;

/**
 * Réponse d'erreur standard de l'API.
 *
 * @param timestamp moment de l'erreur
 * @param status    statut HTTP (404, 409...)
 * @param code      code stable lisible par le frontend (voir ErrorCode)
 * @param message   explication lisible par un humain
 * @param path      URL appelée
 * @param details   détails complémentaires (ex : un message par champ invalide), liste vide sinon
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String code,
        String message,
        String path,
        List<String> details) {
}
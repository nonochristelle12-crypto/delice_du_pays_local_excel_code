package com.lesdelicesdupays.backend.mapper;

import java.util.Collections;
import java.util.List;

import com.lesdelicesdupays.backend.dto.response.ServerCallResponse;
import com.lesdelicesdupays.backend.model.ServerCall;

/**
 * Mapper statique pour convertir ServerCall (entité MongoDB) en ServerCallResponse (DTO API).
 */
public final class ServerCallMapper {

    private ServerCallMapper() {
        // Classe utilitaire : pas d'instanciation
    }

    /**
     * Convertit un ServerCall en ServerCallResponse sans numéro de table.
     * @param call Entité source (peut être null)
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static ServerCallResponse toResponse(ServerCall call) {
        return toResponse(call, null);
    }

    /**
     * Convertit un ServerCall en ServerCallResponse en y ajoutant le numéro de table.
     * @param call Entité source (peut être null)
     * @param tableNumber Numéro lisible de la table (peut être null)
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static ServerCallResponse toResponse(ServerCall call, Integer tableNumber) {
        if (call == null) {
            return null;
        }
        return new ServerCallResponse(
                call.getId(),
                call.getTableId(),
                tableNumber,
                call.getStatus(),
                call.getCalledAt(),
                call.getAcknowledgedAt(),
                call.getAcknowledgedBy()
        );
    }

    /**
     * Convertit une liste de ServerCall en liste de ServerCallResponse.
     * @param calls Liste d'entités source
     * @return Liste de DTO de réponse (même ordre)
     */
    public static List<ServerCallResponse> toResponseList(List<ServerCall> calls) {
        if (calls == null) {
            return Collections.emptyList();
        }
        return calls.stream()
                .map(ServerCallMapper::toResponse)
                .toList();
    }
}

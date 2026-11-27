package com.lesdelicesdupays.backend.mapper;

import java.util.Collections;
import java.util.List;

import com.lesdelicesdupays.backend.dto.response.ClientSessionResponse;
import com.lesdelicesdupays.backend.dto.response.OpenSessionResponse;
import com.lesdelicesdupays.backend.model.ClientSession;

/**
 * Mapper statique pour convertir ClientSession en DTO.
 * Le jeton n'est copié que dans OpenSessionResponse (ouverture de session).
 */
public final class ClientSessionMapper {

    private ClientSessionMapper() {
        // Classe utilitaire : pas d'instanciation
    }

    /**
     * Convertit une session en DTO destiné au personnel (sans jeton).
     * @param session Entité source (peut être null)
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static ClientSessionResponse toResponse(ClientSession session) {
        if (session == null) {
            return null;
        }
        return new ClientSessionResponse(
                session.getId(),
                session.getTableId(),
                session.getStatus(),
                session.getOpenedAt(),
                session.getLastActivityAt()
        );
    }

    /**
     * Convertit une session fraîchement ouverte en DTO contenant le jeton (à n'utiliser qu'à l'ouverture).
     * @param session Entité source (peut être null)
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static OpenSessionResponse toOpenResponse(ClientSession session) {
        if (session == null) {
            return null;
        }
        return new OpenSessionResponse(
                session.getId(),
                session.getToken(),
                session.getTableId(),
                session.getOpenedAt()
        );
    }

    /**
     * Convertit une liste de sessions en liste de DTO destinés au personnel.
     * @param sessions Liste d'entités source
     * @return Liste de DTO de réponse (même ordre)
     */
    public static List<ClientSessionResponse> toResponseList(List<ClientSession> sessions) {
        if (sessions == null) {
            return Collections.emptyList();
        }
        return sessions.stream()
                .map(ClientSessionMapper::toResponse)
                .toList();
    }
}
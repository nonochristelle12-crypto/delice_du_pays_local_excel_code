package com.lesdelicesdupays.backend.mapper;

import java.util.Collections;
import java.util.List;

import com.lesdelicesdupays.backend.dto.response.UserResponse;
import com.lesdelicesdupays.backend.model.User;

/**
 * Mapper statique pour convertir User (entité MongoDB) en UserResponse (DTO API).
 * Le hash du mot de passe n'est volontairement jamais copié.
 */
public final class UserMapper {

    private UserMapper() {
        // Classe utilitaire : pas d'instanciation
    }

    /**
     * Convertit un User en UserResponse.
     * @param user Entité source (peut être null)
     * @return DTO de réponse ou null si l'entrée est null
     */
    public static UserResponse toResponse(User user) {
        if (user == null) {
            return null;
        }
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.isActive(),
                user.isMustChangePassword(),
                user.getCreatedAt(),
                user.getLastLoginAt()
        );
    }

    /**
     * Convertit une liste de User en liste de UserResponse.
     * @param users Liste d'entités source
     * @return Liste de DTO de réponse (même ordre)
     */
    public static List<UserResponse> toResponseList(List<User> users) {
        if (users == null) {
            return Collections.emptyList();
        }
        return users.stream()
                .map(UserMapper::toResponse)
                .toList();
    }
}
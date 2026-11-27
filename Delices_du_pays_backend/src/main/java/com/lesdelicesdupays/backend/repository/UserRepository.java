package com.lesdelicesdupays.backend.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.model.User;

/**
 * Repository Spring Data MongoDB pour l'entité User (collection "users").
 */
public interface UserRepository extends MongoRepository<User, UUID> {

    // Connexion : retrouve le compte par son email (0 ou 1 résultat, l'email est unique ; le service le met en minuscules avant la recherche)
    Optional<User> findByEmail(String email);

    // Création d'un compte : vérifie qu'aucun compte n'utilise déjà cet email (message d'erreur propre avant d'atteindre l'index unique)
    boolean existsByEmail(String email);

    // Notifications : tous les comptes actifs ayant l'un des rôles donnés (ex : serveurs et cuisiniers pour MENU_UPDATED)
    List<User> findByRoleInAndActiveTrue(Collection<Role> roles);
}
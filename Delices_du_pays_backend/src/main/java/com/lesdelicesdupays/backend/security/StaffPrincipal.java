package com.lesdelicesdupays.backend.security;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.lesdelicesdupays.backend.enums.Role;
import com.lesdelicesdupays.backend.model.User;

/**
 * Identité du membre du personnel connecté (construite à chaque requête à partir de la base).
 */
public class StaffPrincipal implements UserDetails { // UserDetails : interface standard de Spring Security

    private final UUID id;
    private final String email;
    private final Role role;
    private final boolean active;

    public StaffPrincipal(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.role = user.getRole();
        this.active = user.isActive();
    }

    public UUID getId() {
        return id;
    }

    public Role getRole() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name())); // ex : ROLE_SERVER, testé par hasRole("SERVER")
    }

    @Override
    public String getPassword() {
        return null; // inutile : l'authentification se fait par le jeton, le hash n'est jamais gardé ici
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return active; // false = compte désactivé
    }
}
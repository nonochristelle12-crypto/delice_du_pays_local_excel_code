package com.lesdelicesdupays.backend.model; // Package des entités

import java.time.Instant; // Type Java pour représenter un instant précis (date + heure, en UTC)

import org.springframework.data.mongodb.core.index.Indexed;    // Demande la création d'un index sur un champ
import org.springframework.data.mongodb.core.mapping.Document; // Associe la classe à une collection MongoDB

import com.lesdelicesdupays.backend.enums.Role; // Rôles du personnel (SERVER, COOK, ADMIN)

/**
 * Compte du personnel. Le rôle détermine ce que la personne a le droit de faire.
 * Le client n'a pas de compte : il est identifié par une ClientSession.
 */
@Document(collection = "users") // Stockée dans la collection MongoDB "users" (1 document = 1 compte)
public class User extends SyncDocument { // Reprend id, updatedAt et synced de SyncDocument

    @Indexed(unique = true) // Index unique : deux comptes ne peuvent pas avoir le même email
    private String email; // Email de connexion (le service le met en minuscules avant de l'enregistrer)

    private String passwordHash; // Mot de passe haché (jamais le mot de passe en clair, jamais renvoyé dans une réponse)

    private String fullName; // Nom complet affiché dans l'application

    private Role role; // Rôle du compte : SERVER, COOK ou ADMIN

    private boolean active = true; // Compte actif ; false = compte désactivé, la connexion est refusée

    private boolean mustChangePassword = false; // true = l'utilisateur doit changer son mot de passe à la prochaine connexion (compte créé ou réinitialisé par l'admin)

    private Instant createdAt = Instant.now(); // Date de création du compte

    private Instant lastLoginAt; // Date de la dernière connexion réussie (null tant qu'il ne s'est jamais connecté)

    public User() { // Constructeur sans paramètre : OBLIGATOIRE pour Spring Data
    }

    public User(String email, String passwordHash, String fullName, Role role) { // Constructeur pratique (fixtures, tests)
        this.email = email; // Range l'email
        this.passwordHash = passwordHash; // Range le mot de passe haché
        this.fullName = fullName; // Range le nom complet
        this.role = role; // Range le rôle
    }

    public String getEmail() { // Getter de l'email
        return email; // Renvoie l'email
    }

    public void setEmail(String email) { // Setter de l'email
        this.email = email; // Affecte l'email
    }

    public String getPasswordHash() { // Getter du mot de passe haché
        return passwordHash; // Renvoie le hash
    }

    public void setPasswordHash(String passwordHash) { // Setter du mot de passe haché
        this.passwordHash = passwordHash; // Affecte le hash
    }

    public String getFullName() { // Getter du nom complet
        return fullName; // Renvoie le nom
    }

    public void setFullName(String fullName) { // Setter du nom complet
        this.fullName = fullName; // Affecte le nom
    }

    public Role getRole() { // Getter du rôle
        return role; // Renvoie le rôle
    }

    public void setRole(Role role) { // Setter du rôle
        this.role = role; // Affecte le rôle
    }

    public boolean isActive() { // Getter du booléen active
        return active; // Renvoie true si le compte est actif
    }

    public void setActive(boolean active) { // Setter du booléen active
        this.active = active; // Affecte la valeur
    }

    public boolean isMustChangePassword() { // Getter du booléen mustChangePassword
        return mustChangePassword; // Renvoie true si le changement de mot de passe est obligatoire
    }

    public void setMustChangePassword(boolean mustChangePassword) { // Setter du booléen mustChangePassword
        this.mustChangePassword = mustChangePassword; // Affecte la valeur
    }

    public Instant getCreatedAt() { // Getter de la date de création
        return createdAt; // Renvoie la date
    }

    public void setCreatedAt(Instant createdAt) { // Setter de la date de création
        this.createdAt = createdAt; // Affecte la date
    }

    public Instant getLastLoginAt() { // Getter de la date de dernière connexion
        return lastLoginAt; // Renvoie la date
    }

    public void setLastLoginAt(Instant lastLoginAt) { // Setter de la date de dernière connexion
        this.lastLoginAt = lastLoginAt; // Affecte la date
    }
}
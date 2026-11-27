package com.lesdelicesdupays.backend.model;

import java.time.Instant; // Type Java pour représenter un instant précis (date + heure, en UTC)
import java.util.UUID;

import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.lesdelicesdupays.backend.enums.SessionStatus; // États d'une session (ACTIVE, CLOSED)

/**
 * Session d'un client à une table : remplace le compte, car le client n'en a pas.
 * Association : Table 1—N ClientSession, ClientSession 1—N Commande.
 */
@Document(collection = "client_sessions")
@CompoundIndex(name = "idx_status_lastActivity", def = "{ 'status': 1, 'lastActivityAt': 1 }") // Retrouve vite les sessions actives inactives depuis plus d'1 h
public class ClientSession extends SyncDocument {

    @Indexed(unique = true) // Index unique : un jeton identifie une seule session
    private String token; // Jeton aléatoire non devinable, généré par le service, que le navigateur renvoie à chaque requête

    @Indexed // Index sur tableId : accélère la recherche "les sessions d'une table"
    private UUID tableId; // Référence vers la table (RestaurantTable)

    private SessionStatus status = SessionStatus.ACTIVE; // État de la session, ACTIVE par défaut

    private Instant openedAt = Instant.now(); // Date d'ouverture de la session

    private Instant lastActivityAt = Instant.now(); // Dernière activité du client (sert à fermer les sessions inactives)

    public ClientSession() { // Constructeur sans paramètre : OBLIGATOIRE pour Spring Data
    }

    public ClientSession(UUID tableId, String token) { // Constructeur pratique (fixtures, tests)
        this.tableId = tableId; // Range l'id de la table
        this.token = token; // Range le jeton
    }

    public String getToken() { // Getter du jeton
        return token; // Renvoie le jeton
    }

    public void setToken(String token) { // Setter du jeton
        this.token = token; // Affecte le jeton
    }

    public UUID getTableId() { // Getter de l'id de la table
        return tableId; // Renvoie l'id
    }

    public void setTableId(UUID tableId) { // Setter de l'id de la table
        this.tableId = tableId; // Affecte l'id
    }

    public SessionStatus getStatus() { // Getter du statut
        return status; // Renvoie le statut
    }

    public void setStatus(SessionStatus status) { // Setter du statut
        this.status = status; // Affecte le statut
    }

    public Instant getOpenedAt() { // Getter de la date d'ouverture
        return openedAt; // Renvoie la date
    }

    public void setOpenedAt(Instant openedAt) { // Setter de la date d'ouverture
        this.openedAt = openedAt; // Affecte la date
    }

    public Instant getLastActivityAt() { // Getter de la dernière activité
        return lastActivityAt; // Renvoie la date
    }

    public void setLastActivityAt(Instant lastActivityAt) { // Setter de la dernière activité
        this.lastActivityAt = lastActivityAt; // Affecte la date
    }
}
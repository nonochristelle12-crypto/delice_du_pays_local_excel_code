package com.lesdelicesdupays.backend.model;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.lesdelicesdupays.backend.enums.CallStatus; // États d'un appel (PENDING, ACKNOWLEDGED)

/**
 * Appel du serveur (bip) envoyé par un client depuis sa table.
 * Associations : ClientSession 1—N ServerCall (émet), User(serveur) 1—N ServerCall (acquitte).
 */
@Document(collection = "server_calls")
public class ServerCall extends SyncDocument {

    @Indexed // Index sur tableId : accélère la recherche par table
    private UUID tableId; // Référence vers la table qui appelle (RestaurantTable)

    private UUID sessionId; // Référence vers la session du client qui a appelé (ClientSession)

    @Indexed // Index sur status : accélère le filtre "les appels en attente"
    private CallStatus status = CallStatus.PENDING; // État de l'appel, PENDING par défaut

    private Instant calledAt = Instant.now(); // Heure de l'appel

    private Instant acknowledgedAt; // Heure de l'acquittement (null tant que l'appel est en attente)

    private UUID acknowledgedBy; // Référence vers le serveur qui a acquitté (User), null tant que l'appel est en attente

    public ServerCall() { // Constructeur sans paramètre : OBLIGATOIRE pour Spring Data
    }

    public ServerCall(UUID tableId, UUID sessionId) { // Constructeur pratique (fixtures, tests)
        this.tableId = tableId; // Range l'id de la table
        this.sessionId = sessionId; // Range l'id de la session
    }

    public UUID getTableId() { // Getter de l'id de la table
        return tableId; // Renvoie l'id
    }

    public void setTableId(UUID tableId) { // Setter de l'id de la table
        this.tableId = tableId; // Affecte l'id
    }

    public UUID getSessionId() { // Getter de l'id de la session
        return sessionId; // Renvoie l'id
    }

    public void setSessionId(UUID sessionId) { // Setter de l'id de la session
        this.sessionId = sessionId; // Affecte l'id
    }

    public CallStatus getStatus() { // Getter du statut
        return status; // Renvoie le statut
    }

    public void setStatus(CallStatus status) { // Setter du statut
        this.status = status; // Affecte le statut
    }

    public Instant getCalledAt() { // Getter de l'heure d'appel
        return calledAt; // Renvoie l'heure
    }

    public void setCalledAt(Instant calledAt) { // Setter de l'heure d'appel
        this.calledAt = calledAt; // Affecte l'heure
    }

    public Instant getAcknowledgedAt() { // Getter de l'heure d'acquittement
        return acknowledgedAt; // Renvoie l'heure
    }

    public void setAcknowledgedAt(Instant acknowledgedAt) { // Setter de l'heure d'acquittement
        this.acknowledgedAt = acknowledgedAt; // Affecte l'heure
    }

    public UUID getAcknowledgedBy() { // Getter du serveur qui a acquitté
        return acknowledgedBy; // Renvoie l'id
    }

    public void setAcknowledgedBy(UUID acknowledgedBy) { // Setter du serveur qui a acquitté
        this.acknowledgedBy = acknowledgedBy; // Affecte l'id
    }
}
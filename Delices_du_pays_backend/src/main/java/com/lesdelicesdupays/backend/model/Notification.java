package com.lesdelicesdupays.backend.model;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.lesdelicesdupays.backend.enums.NotificationType; // Types de notifications

/**
 * Notification temps réel adressée à un membre du personnel ou à un client.
 * Associations : User 0..1—N Notification (destinataire), ClientSession 0..1—N Notification (destinataire client).
 */
@Document(collection = "notifications")
public class Notification extends SyncDocument {

    private NotificationType type;

    private String message; // Texte affiché au destinataire

    @Indexed // Index sur recipientUserId : accélère la recherche "les notifications d'un employé"
    private UUID recipientUserId; // Destinataire membre du personnel (User) ; null si la notification vise un client

    @Indexed // Index sur recipientSessionId : accélère la recherche "les notifications d'un client"
    private UUID recipientSessionId; // Destinataire client (ClientSession) ; null si la notification vise un employé

    private boolean read = false; // false tant que le destinataire ne l'a pas lue

    private Instant createdAt = Instant.now(); // Date de création de la notification

    public Notification() { // Constructeur sans paramètre : OBLIGATOIRE pour Spring Data
    }

    public Notification(NotificationType type, String message) { // Constructeur pratique (fixtures, tests) ; le destinataire se règle avec les setters
        this.type = type; // Range le type
        this.message = message; // Range le message
    }

    public NotificationType getType() { // Getter du type
        return type; // Renvoie le type
    }

    public void setType(NotificationType type) { // Setter du type
        this.type = type; // Affecte le type
    }

    public String getMessage() { // Getter du message
        return message; // Renvoie le message
    }

    public void setMessage(String message) { // Setter du message
        this.message = message; // Affecte le message
    }

    public UUID getRecipientUserId() { // Getter du destinataire employé
        return recipientUserId; // Renvoie l'id
    }

    public void setRecipientUserId(UUID recipientUserId) { // Setter du destinataire employé
        this.recipientUserId = recipientUserId; // Affecte l'id
    }

    public UUID getRecipientSessionId() { // Getter du destinataire client
        return recipientSessionId; // Renvoie l'id
    }

    public void setRecipientSessionId(UUID recipientSessionId) { // Setter du destinataire client
        this.recipientSessionId = recipientSessionId; // Affecte l'id
    }

    public boolean isRead() { // Getter du booléen read
        return read; // Renvoie true si la notification a été lue
    }

    public void setRead(boolean read) { // Setter du booléen read
        this.read = read; // Affecte la valeur
    }

    public Instant getCreatedAt() { // Getter de la date de création
        return createdAt; // Renvoie la date
    }

    public void setCreatedAt(Instant createdAt) { // Setter de la date de création
        this.createdAt = createdAt; // Affecte la date
    }
}
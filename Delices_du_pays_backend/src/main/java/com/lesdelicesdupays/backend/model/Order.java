package com.lesdelicesdupays.backend.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;  // Implémentation de liste modifiable
import java.util.List;       // Type liste
import java.util.UUID;

import org.springframework.data.mongodb.core.index.CompoundIndex; // Index portant sur plusieurs champs à la fois
import org.springframework.data.mongodb.core.index.Indexed;       // Demande la création d'un index sur un champ
import org.springframework.data.mongodb.core.mapping.Document;    // Associe la classe à une collection MongoDB

import com.lesdelicesdupays.backend.enums.OrderStatus; // Énumération des statuts de commande

/**
 * Commande passée par un client à une table.
 * Associations : Table 1—N Commande, ClientSession 1—N Commande, Commande 1—N OrderItem (composition).
 * Ne contient que des données : les changements de statut sont gérés par OrderService.
 */
@Document(collection = "orders")
@CompoundIndex(name = "idx_status_createdAt", def = "{ 'status': 1, 'createdAt': 1 }") // File d'attente cuisine et file serveur (après délai) : premier arrivé, premier servi
@CompoundIndex(name = "idx_session_clientRequestId",
        def = "{ 'sessionId': 1, 'clientRequestId': 1 }",
        unique = true,
        partialFilter = "{ 'clientRequestId': { $type: 'string' } }") // Idempotence des retries offline : un seul document par (session, identifiant client)
public class Order extends SyncDocument { // Reprend id, updatedAt et synced de SyncDocument

    @Indexed // Index pour retrouver les commandes d'une table
    private UUID tableId; // Référence vers la table (RestaurantTable)

    private int tableNumber; // Numéro de table recopié à la création : le ticket garde le bon numéro même si la table est renommée ou supprimée

    @Indexed // Index pour retrouver les commandes d'un client (suivi, vérification du propriétaire à l'annulation)
    private UUID sessionId; // Référence vers la session client qui a passé la commande (ClientSession)

    private String clientRequestId; // Identifiant d'idempotence fourni par la PWA (null si absent)

    @Indexed // Index pour la file d'attente par statut
    private OrderStatus status = OrderStatus.PENDING; // Statut de la commande, PENDING par défaut

    private String notes; // commentaires du client

    private List<OrderItem> items = new ArrayList<>(); // Lignes de commande, jamais null (liste vide par défaut)

    private String rejectionReason; // Motif du dernier rejet par le serveur

    private String cancellationReason; // Motif d'annulation si status = CANCELLED

    private BigDecimal total; // Total de la commande (calculé par le service à partir des lignes non annulées)

    @Indexed // Index pour les recherches par date de création ; sert aussi à appliquer le délai avant l'arrivée chez le serveur
    private Instant createdAt = Instant.now(); // Initialisée ici car l'id est fourni à l'avance : Spring Data ne remplirait pas @CreatedDate

    private Instant completedAt; // Horodatage du passage en COMPLETED (null tant que la commande n'est pas terminée) : base du temps moyen de préparation

    public Order() { // Constructeur sans paramètre : OBLIGATOIRE pour Spring Data
    }

    public Order(UUID tableId, OrderStatus status, String notes, List<OrderItem> items, String rejectionReason, String cancellationReason, BigDecimal total) { // Constructeur pratique (fixtures, tests)
        this.tableId = tableId; // Range l'id de la table
        this.status = status; // Range le statut
        this.notes = notes; // Range les notes
        this.items = items; // Range les lignes
        this.rejectionReason = rejectionReason; // Range le motif de rejet
        this.cancellationReason = cancellationReason; // Range le motif d'annulation
        this.total = total; // Range le total
    }

    public UUID getTableId() { // Getter de l'id de la table
        return tableId; // Renvoie l'id
    }

    public void setTableId(UUID tableId) { // Setter de l'id de la table
        this.tableId = tableId; // Affecte l'id
    }

    public int getTableNumber() { // Getter du numéro de table
        return tableNumber; // Renvoie le numéro recopié à la création
    }

    public void setTableNumber(int tableNumber) { // Setter du numéro de table
        this.tableNumber = tableNumber; // Affecte le numéro
    }

    public UUID getSessionId() { // Getter de l'id de la session client
        return sessionId; // Renvoie l'id
    }

    public void setSessionId(UUID sessionId) { // Setter de l'id de la session client
        this.sessionId = sessionId; // Affecte l'id
    }

    public String getClientRequestId() { // Getter de l'identifiant d'idempotence
        return clientRequestId; // Renvoie l'identifiant fourni par la PWA
    }

    public void setClientRequestId(String clientRequestId) { // Setter de l'identifiant d'idempotence
        this.clientRequestId = clientRequestId; // Affecte l'identifiant
    }

    public OrderStatus getStatus() { // Getter du statut
        return status; // Renvoie le statut
    }

    public void setStatus(OrderStatus status) { // Setter du statut (appelé uniquement par OrderServiceImpl après vérification de la transition)
        this.status = status; // Affecte le statut
    }

    public String getNotes() { // Getter des notes
        return notes; // Renvoie les notes
    }

    public void setNotes(String notes) { // Setter des notes
        this.notes = notes; // Affecte les notes
    }

    public List<OrderItem> getItems() { // Getter des lignes
        return items; // Renvoie les lignes
    }

    public void setItems(List<OrderItem> items) { // Setter des lignes
        this.items = items; // Affecte les lignes
    }

    public String getRejectionReason() { // Getter du motif de rejet
        return rejectionReason; // Renvoie le motif
    }

    public void setRejectionReason(String rejectionReason) { // Setter du motif de rejet
        this.rejectionReason = rejectionReason; // Affecte le motif
    }

    public String getCancellationReason() { // Getter du motif d'annulation
        return cancellationReason; // Renvoie le motif
    }

    public void setCancellationReason(String cancellationReason) { // Setter du motif d'annulation
        this.cancellationReason = cancellationReason; // Affecte le motif
    }

    public BigDecimal getTotal() { // Getter du total
        return total; // Renvoie le total
    }

    public void setTotal(BigDecimal total) { // Setter du total
        this.total = total; // Affecte le total
    }

    public Instant getCreatedAt() { // Getter de la date de création
        return createdAt; // Renvoie la date
    }

    public void setCreatedAt(Instant createdAt) { // Setter de la date de création
        this.createdAt = createdAt; // Affecte la date
    }

    public Instant getCompletedAt() { // Getter de la date de fin de préparation
        return completedAt; // Null si la commande n'est pas encore terminée
    }

    public void setCompletedAt(Instant completedAt) { // Setter de la date de fin de préparation
        this.completedAt = completedAt; // Affecte la date
    }
}
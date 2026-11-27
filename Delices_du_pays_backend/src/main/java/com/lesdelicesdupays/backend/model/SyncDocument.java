package com.lesdelicesdupays.backend.model; // Package qui regroupe les entités (les "documents" MongoDB)

import java.time.Instant; // Type Java pour représenter un instant précis (date + heure, en UTC)
import java.util.UUID;    // Type Java pour les identifiants universels uniques

import org.springframework.data.annotation.Id;               // Marque le champ qui sert d'identifiant du document
import org.springframework.data.annotation.LastModifiedDate; // Spring remplit ce champ automatiquement à chaque sauvegarde
import org.springframework.data.mongodb.core.index.Indexed;  // Demande à MongoDB de créer un index sur ce champ

/**
 * Classe de base commune à toutes les entités.
 * Elle porte les 3 champs nécessaires à la synchronisation hors-ligne (Sprint 7) : id, updatedAt, synced.
 * "abstract" : on ne peut pas créer un SyncDocument directement, seulement des classes qui en héritent.
 */
public abstract class SyncDocument { // Les entités (Category, Dish...) vont "hériter" de cette classe avec "extends"

    @Id // Ce champ devient le champ "_id" du document MongoDB (indexé automatiquement par MongoDB)
    private UUID id = UUID.randomUUID(); // Par défaut on génère un UUID v4 ; s'il est fourni par le client, on le remplace avec setId()

    @Indexed // Index pour retrouver rapidement les documents modifiés depuis une date (utile à la synchronisation)
    @LastModifiedDate // Spring met à jour ce champ tout seul à chaque save() (nécessite @EnableMongoAuditing, voir MongoConfig)
    private Instant updatedAt; // Date de la dernière modification, utilisée pour détecter les conflits de synchronisation

    private boolean synced = true; // Toujours true sur le serveur local (il est la source de vérité locale)

    public UUID getId() { // Getter : permet de LIRE l'id depuis l'extérieur de la classe
        return id; // Renvoie la valeur du champ id
    }

    public void setId(UUID id) { // Setter : permet de MODIFIER l'id (ex : conserver l'UUID généré par le client)
        this.id = id; // "this.id" désigne le champ de la classe, "id" le paramètre reçu
    }

    public Instant getUpdatedAt() { // Getter de la date de dernière modification
        return updatedAt; // Renvoie la valeur du champ updatedAt
    }

    public void setUpdatedAt(Instant updatedAt) { // Setter (surtout utile pour les tests et la synchronisation future)
        this.updatedAt = updatedAt; // Affecte la nouvelle valeur au champ
    }

    public boolean isSynced() { // Getter d'un booléen : par convention Java, il s'appelle "isXxx" au lieu de "getXxx"
        return synced; // Renvoie la valeur du champ synced
    }

    public void setSynced(boolean synced) { // Setter du booléen synced
        this.synced = synced; // Affecte la nouvelle valeur au champ
    }
}

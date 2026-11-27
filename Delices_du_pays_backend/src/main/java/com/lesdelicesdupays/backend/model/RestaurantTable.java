package com.lesdelicesdupays.backend.model; // Package des entités

import org.springframework.data.mongodb.core.index.Indexed;    // Demande la création d'un index sur un champ
import org.springframework.data.mongodb.core.mapping.Document; // Associe la classe à une collection MongoDB

/**
 * Table de restaurant. Chaque table a un numéro unique, un état (active/inactive) et un QR code.
 * Association : Table 1—N Commande.
 */
@Document(collection = "restaurant_tables") // Stockée dans la collection MongoDB "restaurant_tables"
public class RestaurantTable extends SyncDocument { // Reprend id, updatedAt et synced de SyncDocument

    @Indexed(unique = true) // Index unique sur le numéro de table : garantit qu'aucune table n'a le même numéro
    private int number; // Numéro de table (unique)

    private String qrCodeUrl; // Adresse contenue dans le QR code de la table (renseignée par TableService)

    private boolean active = true; // Active/inactive : le restaurant peut désactiver une table (ex : travaux, disparition)

    public RestaurantTable() { // Constructeur sans paramètre : OBLIGATOIRE pour Spring Data
    }

    public RestaurantTable(int number, boolean active) { // Constructeur pratique (fixtures, tests)
        this.number = number; // Range le numéro
        this.active = active; // Range l'état actif/inactif
    }

    public int getNumber() { // Getter du numéro
        return number; // Renvoie le numéro
    }

    public void setNumber(int number) { // Setter du numéro
        this.number = number; // Affecte le numéro
    }

    public String getQrCodeUrl() { // Getter de l'adresse du QR code
        return qrCodeUrl; // Renvoie l'adresse
    }

    public void setQrCodeUrl(String qrCodeUrl) { // Setter de l'adresse du QR code
        this.qrCodeUrl = qrCodeUrl; // Affecte l'adresse
    }

    public boolean isActive() { // Getter du booléen active
        return active; // Renvoie true si la table est active
    }

    public void setActive(boolean active) { // Setter du booléen active
        this.active = active; // Affecte la valeur
    }
}
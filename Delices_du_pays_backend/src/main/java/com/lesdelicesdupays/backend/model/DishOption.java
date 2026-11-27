package com.lesdelicesdupays.backend.model;

import java.math.BigDecimal; // Nombre décimal exact, à utiliser pour les montants d'argent
import java.util.UUID;       // Type identifiant universel

import org.springframework.data.mongodb.core.index.Indexed;    // Demande la création d'un index sur un champ
import org.springframework.data.mongodb.core.mapping.Document; // Associe la classe à une collection MongoDB

/**
 * Option d'un plat (ex : "sans piment", "supplément fromage").
 * Elle appartient à un plat (relation : Dish 1 --- N DishOption).
 * Les options choisies par le client sont enregistrées sur la ligne de commande (OrderItem).
 */
@Document(collection = "dish_options") // Stockée dans la collection MongoDB "dish_options" (1 document = 1 option)
public class DishOption extends SyncDocument {

    private String name; // Nom de l'option (ex : "Sans piment")

    private BigDecimal extraPrice = BigDecimal.ZERO; // Supplément de prix en XAF ; 0 par défaut (option gratuite), jamais null

    @Indexed // Index sur published : accélère le filtre "seulement les options publiées"
    private boolean published = true; // Version publiée du menu : seules les options publiées sont visibles par les clients

    @Indexed // Index sur dishId : accélère la recherche "toutes les options d'un plat"
    private UUID dishId; // Référence vers le plat (on stocke l'id du Dish, pas l'objet entier)

    private boolean deleted = false; // Archivée : l'option a déjà été commandée donc on la garde pour l'historique, mais elle n'apparaît plus nulle part (published est alors forcé à false)

    public boolean isDeleted() { // Getter du booléen deleted
        return deleted; // Renvoie true si l'option est archivée
    }
    public DishOption() { // Constructeur sans paramètre : OBLIGATOIRE pour Spring Data
    }

    public DishOption(String name, BigDecimal extraPrice, UUID dishId) { // Constructeur pratique (fixtures, tests)
        this.name = name; // Range le nom
        this.extraPrice = extraPrice; // Range le supplément de prix
        this.dishId = dishId; // Range l'id du plat
    }


    public void setDeleted(boolean deleted) { // Setter du booléen deleted
        this.deleted = deleted; // Affecte la valeur
    }

    public String getName() { // Getter du nom
        return name; // Renvoie le nom
    }

    public void setName(String name) { // Setter du nom
        this.name = name; // Affecte le nom
    }

    public BigDecimal getExtraPrice() { // Getter du supplément de prix
        return extraPrice; // Renvoie le supplément
    }

    public void setExtraPrice(BigDecimal extraPrice) { // Setter du supplément de prix
        this.extraPrice = extraPrice; // Affecte le supplément
    }

    public boolean isPublished() { // Getter du booléen published
        return published; // Renvoie true si l'option est publiée
    }

    public void setPublished(boolean published) { // Setter du booléen published
        this.published = published; // Affecte la valeur
    }

    public UUID getDishId() { // Getter de l'id du plat
        return dishId; // Renvoie l'id
    }

    public void setDishId(UUID dishId) { // Setter de l'id du plat
        this.dishId = dishId; // Affecte l'id
    }
}
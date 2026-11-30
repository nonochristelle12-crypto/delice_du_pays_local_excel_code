package com.lesdelicesdupays.backend.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Ligne de commande (OrderItem). Imbriquée dans Order (composition).
 * Pas d'annotation @Document : elle est stockée dans la liste "items" du document Order.
 * Ne contient que des données : l'annulation d'une ligne est gérée par OrderService.
 */
public class OrderItem { // Pas de "extends SyncDocument" : la ligne n'a pas de collection propre

    private UUID id; // Identifiant unique de la ligne (pour l'annulation ciblée d'un plat)

    private UUID dishId; // Référence vers le plat commandé (Dish)

    private List<UUID> optionIds = new ArrayList<>(); // Anciennes options (DishOption) ; conservé pour rester lisible sur les commandes historiques

    private List<UUID> accompanimentIds = new ArrayList<>(); // Accompagnements partagés choisis (DDP-67) ; vide par défaut, jamais null

    private int quantity; // Quantité commandée

    private BigDecimal unitPrice; // Prix unitaire au moment de la commande (photo du prix, supplément des options compris)

    private String notes; // Remarques/instructions spécifiques (ex : "bien cuit")

    private boolean cancelled = false; // État d'annulation de cette ligne

    private String cancellationReason; // Motif d'annulation si cancelled = true

    public OrderItem() { // Constructeur sans paramètre : OBLIGATOIRE pour Spring Data
    }

    public OrderItem(UUID id, UUID dishId, int quantity, BigDecimal unitPrice, String notes) { // Constructeur pratique (fixtures, tests)
        this.id = id; // Range l'id de la ligne
        this.dishId = dishId; // Range l'id du plat
        this.quantity = quantity; // Range la quantité
        this.unitPrice = unitPrice; // Range le prix unitaire
        this.notes = notes; // Range les remarques
    }

    public UUID getId() { // Getter de l'id de la ligne
        return id; // Renvoie l'id
    }

    public void setId(UUID id) { // Setter de l'id de la ligne
        this.id = id; // Affecte l'id
    }

    public UUID getDishId() { // Getter de l'id du plat
        return dishId; // Renvoie l'id
    }

    public void setDishId(UUID dishId) { // Setter de l'id du plat
        this.dishId = dishId; // Affecte l'id
    }

    public List<UUID> getOptionIds() { // Getter des options choisies
        return optionIds; // Renvoie la liste
    }

    public void setOptionIds(List<UUID> optionIds) { // Setter des options choisies
        this.optionIds = optionIds; // Affecte la liste
    }

    public List<UUID> getAccompanimentIds() { // Getter des accompagnements choisis
        return accompanimentIds; // Renvoie la liste
    }

    public void setAccompanimentIds(List<UUID> accompanimentIds) { // Setter des accompagnements choisis
        this.accompanimentIds = accompanimentIds; // Affecte la liste
    }

    public int getQuantity() { // Getter de la quantité
        return quantity; // Renvoie la quantité
    }

    public void setQuantity(int quantity) { // Setter de la quantité
        this.quantity = quantity; // Affecte la quantité
    }

    public BigDecimal getUnitPrice() { // Getter du prix unitaire
        return unitPrice; // Renvoie le prix
    }

    public void setUnitPrice(BigDecimal unitPrice) { // Setter du prix unitaire
        this.unitPrice = unitPrice; // Affecte le prix
    }

    public String getNotes() { // Getter des remarques
        return notes; // Renvoie les remarques
    }

    public void setNotes(String notes) { // Setter des remarques
        this.notes = notes; // Affecte les remarques
    }

    public boolean isCancelled() { // Getter du booléen cancelled
        return cancelled; // Renvoie true si la ligne est annulée
    }

    public void setCancelled(boolean cancelled) { // Setter du booléen cancelled
        this.cancelled = cancelled; // Affecte la valeur
    }

    public String getCancellationReason() { // Getter du motif d'annulation
        return cancellationReason; // Renvoie le motif
    }

    public void setCancellationReason(String cancellationReason) { // Setter du motif d'annulation
        this.cancellationReason = cancellationReason; // Affecte le motif
    }
}
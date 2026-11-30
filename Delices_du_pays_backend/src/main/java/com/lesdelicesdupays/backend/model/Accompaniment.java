package com.lesdelicesdupays.backend.model;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Accompagnement partagé (ex : « Bâton de manioc », « Plantains supplémentaires »).
 * <p>
 * Contrairement à l'ancienne option ({@link DishOption}), un accompagnement n'appartient pas à un seul plat :
 * il porte un prix unique et peut être associé à plusieurs plats (le plat stocke ses identifiants dans
 * {@code accompanimentIds}). Le cuisinier le gère directement, sans proposition à valider par l'admin (DDP-67).
 */
@Document(collection = "accompaniments") // Collection MongoDB "accompaniments" (1 document = 1 accompagnement)
public class Accompaniment extends SyncDocument {

    private String name; // Nom de l'accompagnement (ex : "Bâton de manioc")

    private BigDecimal extraPrice = BigDecimal.ZERO; // Supplément unique en XAF ; 0 par défaut, jamais null

    private boolean available = true; // Disponibilité en service : le cuisinier peut la passer à false en cas de rupture

    @Indexed // Index sur published : accélère le filtre "seulement les accompagnements publiés"
    private boolean published = true; // Visible par les clients si true

    private boolean deleted = false; // Archivé : n'apparaît plus nulle part (published forcé à false), conservé pour l'historique

    public Accompaniment() { // Constructeur sans paramètre : OBLIGATOIRE pour Spring Data
    }

    public Accompaniment(String name, BigDecimal extraPrice) { // Constructeur pratique (fixtures, tests)
        this.name = name; // Range le nom
        this.extraPrice = extraPrice; // Range le supplément
    }

    public boolean isDeleted() { // Getter du booléen deleted
        return deleted; // Renvoie true si l'accompagnement est archivé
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

    public boolean isAvailable() { // Getter du booléen available
        return available; // Renvoie true si l'accompagnement est disponible
    }

    public void setAvailable(boolean available) { // Setter du booléen available
        this.available = available; // Affecte la valeur
    }

    public boolean isPublished() { // Getter du booléen published
        return published; // Renvoie true si l'accompagnement est publié
    }

    public void setPublished(boolean published) { // Setter du booléen published
        this.published = published; // Affecte la valeur
    }
}

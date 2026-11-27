package com.lesdelicesdupays.backend.model;

import org.springframework.data.mongodb.core.index.Indexed; // Demande la création d'un index sur un champ
import org.springframework.data.mongodb.core.mapping.Document; // Indique que cette classe correspond à une collection MongoDB

/**
 * Catégorie du menu (Entrées, Plats, Boissons, Desserts). Contient des plats.
 */
@Document(collection = "categories") // Cette classe est stockée dans la collection "categories" (1 document = 1 catégorie)
public class Category extends SyncDocument { // "extends" : Category reprend id, updatedAt et synced de SyncDocument

    private String name; // Nom de la catégorie

    @Indexed // Index sur displayOrder : accélère le tri du menu par ordre d'affichage
    private int displayOrder; // Position d'affichage dans le menu (1 = en premier)

    @Indexed // Index sur published : accélère le filtre "seulement les catégories publiées"
    private boolean published = true; // Version publiée du menu : seules les catégories publiées sont visibles par les clients

    @Indexed // Index sur deleted : accélère le filtre des catégories actives
    private boolean deleted = false; // Archivée : la catégorie reste en base pour que la PWA reçoive un tombstone, mais n'apparaît plus nulle part

    public Category() {
        // Constructeur sans paramètre : OBLIGATOIRE pour que Spring recrée l'objet à partir de MongoDB
    }

    public Category(String name, int displayOrder) { // Constructeur pratique pour créer une catégorie en une ligne (fixtures, tests)
        this.name = name; // Range le nom reçu dans le champ name
        this.displayOrder = displayOrder; // Range l'ordre d'affichage reçu dans le champ displayOrder
    }

    public String getName() { // Getter du nom

        return name; // Renvoie le nom
    }

    public void setName(String name) { // Setter du nom

        this.name = name; // Affecte le nouveau nom
    }

    public int getDisplayOrder() { // Getter de l'ordre d'affichage

        return displayOrder; // Renvoie l'ordre d'affichage
    }

    public void setDisplayOrder(int displayOrder) { // Setter de l'ordre d'affichage
        this.displayOrder = displayOrder; // Affecte le nouvel ordre
    }

    public boolean isPublished() { // Getter du booléen published
        return published; // Renvoie true si la catégorie est publiée
    }

    public void setPublished(boolean published) { // Setter du booléen published
        this.published = published; // Affecte la nouvelle valeur
    }

    public boolean isDeleted() { // Getter du booléen deleted
        return deleted; // Renvoie true si la catégorie est archivée
    }

    public void setDeleted(boolean deleted) { // Setter du booléen deleted
        this.deleted = deleted; // Affecte la nouvelle valeur
    }
}

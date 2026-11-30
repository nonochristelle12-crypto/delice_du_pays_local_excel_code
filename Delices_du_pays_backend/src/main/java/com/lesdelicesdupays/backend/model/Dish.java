package com.lesdelicesdupays.backend.model; // Package des entités

import java.math.BigDecimal; // Nombre décimal exact, à utiliser pour les montants d'argent (jamais double ou float)
import java.util.ArrayList;  // Implémentation de liste modifiable
import java.util.List;       // Type liste
import java.util.UUID;       // Type identifiant universel

import org.springframework.data.mongodb.core.index.Indexed;    // Demande la création d'un index sur un champ
import org.springframework.data.mongodb.core.mapping.Document; // Associe la classe à une collection MongoDB

/**
 * Plat du menu. Il appartient à une catégorie (relation : Category 1 --- N Dish).
 */
@Document(collection = "dishes") // Stockée dans la collection MongoDB "dishes" (1 document = 1 plat)
public class Dish extends SyncDocument { // Reprend id, updatedAt et synced de SyncDocument

    private String name; // Nom du plat (ex : "Poulet DG")

    private String description; // Description affichée au client

    private BigDecimal price; // Prix en XAF (le franc CFA n'a pas de centimes, mais BigDecimal reste le type sûr pour l'argent)

    private String imageUrl; // Adresse de la photo du plat

    private List<String> allergens = new ArrayList<>(); // Liste des allergènes (ex : "arachides", "gluten") ; vide par défaut, jamais null

    private List<UUID> accompanimentIds = new ArrayList<>(); // Accompagnements partagés associés à ce plat (DDP-67) ; vide par défaut, jamais null

    private boolean available = true; // Disponibilité en service : le cuisinier peut la passer à false en cas de rupture

    @Indexed // Index sur published : accélère le filtre "seulement les plats publiés"
    private boolean published = true; // Version publiée du menu : seuls les plats publiés sont visibles par les clients

    @Indexed // Index sur categoryId : accélère la recherche "tous les plats d'une catégorie"
    private UUID categoryId; // Référence vers la catégorie (on stocke l'id de la Category, pas l'objet entier)

    private boolean deleted = false; // Archivé : le plat a déjà été commandé donc on le garde pour l'historique, mais il n'apparaît plus nulle part (published est alors forcé à false)

    public boolean isDeleted() { // Getter du booléen deleted
        return deleted; // Renvoie true si le plat est archivé
    }

    public Dish() { // Constructeur sans paramètre : OBLIGATOIRE pour Spring Data
    }

    public Dish(String name, String description, BigDecimal price, UUID categoryId) { // Constructeur pratique (fixtures, tests)
        this.name = name; // Range le nom
        this.description = description; // Range la description
        this.price = price; // Range le prix
        this.categoryId = categoryId; // Range l'id de la catégorie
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

    public String getDescription() { // Getter de la description
        return description; // Renvoie la description
    }

    public void setDescription(String description) { // Setter de la description
        this.description = description; // Affecte la description
    }

    public BigDecimal getPrice() { // Getter du prix
        return price; // Renvoie le prix
    }

    public void setPrice(BigDecimal price) { // Setter du prix
        this.price = price; // Affecte le prix
    }

    public String getImageUrl() { // Getter de l'adresse de l'image
        return imageUrl; // Renvoie l'adresse
    }

    public void setImageUrl(String imageUrl) { // Setter de l'adresse de l'image
        this.imageUrl = imageUrl; // Affecte l'adresse
    }

    public List<String> getAllergens() { // Getter de la liste d'allergènes
        return allergens; // Renvoie la liste
    }

    public void setAllergens(List<String> allergens) { // Setter de la liste d'allergènes
        this.allergens = allergens; // Affecte la liste
    }

    public List<UUID> getAccompanimentIds() { // Getter des accompagnements associés
        return accompanimentIds; // Renvoie la liste
    }

    public void setAccompanimentIds(List<UUID> accompanimentIds) { // Setter des accompagnements associés
        this.accompanimentIds = accompanimentIds; // Affecte la liste
    }

    public boolean isAvailable() { // Getter du booléen available
        return available; // Renvoie true si le plat est disponible
    }
    public void setAvailable(boolean available) { // Setter du booléen available
        this.available = available; // Affecte la valeur
    }
    public boolean isPublished() { // Getter du booléen published
        return published; // Renvoie true si le plat est publié
    }

    public void setPublished(boolean published) { // Setter du booléen published
        this.published = published; // Affecte la valeur
    }

    public UUID getCategoryId() { // Getter de l'id de catégorie
        return categoryId; // Renvoie l'id
    }

    public void setCategoryId(UUID categoryId) { // Setter de l'id de catégorie
        this.categoryId = categoryId; // Affecte l'id
    }
}

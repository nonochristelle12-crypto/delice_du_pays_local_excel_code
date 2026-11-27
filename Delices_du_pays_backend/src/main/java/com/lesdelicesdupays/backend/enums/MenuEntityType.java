package com.lesdelicesdupays.backend.enums; // Package des énumérations

/**
 * Type d'élément du menu concerné par une proposition.
 */
public enum MenuEntityType { // Liste fermée des éléments modifiables du menu

    DISH,     // Un plat
    OPTION,   // Une option d'un plat (ex : sans piment, supplément fromage)
    CATEGORY  // Une catégorie (ex : Entrées, Desserts)
}
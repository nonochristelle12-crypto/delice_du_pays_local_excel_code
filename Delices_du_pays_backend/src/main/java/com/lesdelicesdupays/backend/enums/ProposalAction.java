package com.lesdelicesdupays.backend.enums; // Package des énumérations

/**
 * Type de modification demandé dans une proposition de menu.
 */
public enum ProposalAction { // Liste fermée des actions possibles

    CREATE, // Créer un nouvel élément (ex : un plat du jour)
    UPDATE, // Modifier un élément existant (ex : changer un prix)
    DELETE  // Supprimer un élément existant
}
package com.lesdelicesdupays.backend.enums; // Package des énumérations

/**
 * États possibles d'une proposition de modification du menu.
 */
public enum ProposalStatus { // Liste fermée des états d'une proposition

    PENDING,   // En attente : le cuisinier l'a soumise, l'admin ne l'a pas encore examinée
    PUBLISHED, // Publiée : l'admin a approuvé, la modification est appliquée au menu visible par les clients
    REJECTED   // Rejetée : l'admin a refusé (un motif est obligatoire)
}
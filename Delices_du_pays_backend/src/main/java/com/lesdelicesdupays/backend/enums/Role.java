package com.lesdelicesdupays.backend.enums; // Package qui regroupe toutes les énumérations du projet

/**
 * Rôles du personnel (source : diagramme de classes).
 * Le client n'a pas de rôle : il n'a pas de compte, il est identifié par une ClientSession.
 */
public enum Role { // "enum" : liste fermée de valeurs, on ne peut pas inventer un rôle en dehors de cette liste

    SERVER, // Serveur ou serveuse : gère la salle, valide ou rejette les commandes
    COOK,   // Cuisinier : prépare les plats, propose des modifications du menu
    ADMIN   // Gérant : gère le menu, les tables et les comptes du personnel
    // Un futur rôle = une nouvelle valeur ajoutée ici
}
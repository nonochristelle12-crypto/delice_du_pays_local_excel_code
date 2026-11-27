package com.lesdelicesdupays.backend.enums;

/**
 * Statuts possibles d'une commande
 * Une énumération (enum) est une liste fermée de valeurs : on ne peut pas inventer un statut en dehors de cette liste.
 */
public enum OrderStatus { // "enum" au lieu de "class" : déclare une liste de valeurs fixes

    PENDING,          // En attente : le client a passé la commande, le serveur ne l'a pas encore traitée
    SENT_TO_KITCHEN,  // Envoyée en cuisine : le serveur a transféré la commande au cuisinier
    PREPARING,        // En préparation : le cuisinier a validé la commande et prépare les plats
    COMPLETED,        // Terminée : les plats sont prêts
    REJECTED,         // Rejetée : le serveur a refusé la commande (ex : aucun client à la table)
    CANCELLED         // Annulée : le client, le serveur ou le cuisinier a annulé la commande
}

package com.lesdelicesdupays.backend.enums; // Package des énumérations

/**
 * États possibles d'une session client (liée à une table).
 */
public enum SessionStatus { // Liste fermée des états d'une session

    ACTIVE, // Session ouverte : le client est installé à la table et peut commander
    CLOSED  // Session fermée : paiement validé, session réinitialisée, ou expirée après 1 h d'inactivité
}
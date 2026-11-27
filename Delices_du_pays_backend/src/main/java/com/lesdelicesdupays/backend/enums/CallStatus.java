package com.lesdelicesdupays.backend.enums; // Package des énumérations

/**
 * États possibles d'un appel serveur (bip envoyé par le client depuis sa table).
 */
public enum CallStatus { // Liste fermée des états d'un appel

    PENDING,      // En attente : le client a appelé, le serveur ne l'a encore pris en charge
    ACKNOWLEDGED  // Acquitté : un serveur a pris l'appel en charge, l'alerte s'arrête
}
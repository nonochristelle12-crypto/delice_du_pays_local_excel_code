package com.lesdelicesdupays.backend.enums;

/**
 * Types de notifications envoyées aux utilisateurs et aux clients.
 */
public enum NotificationType {

    ORDER_PLACED,       // Un client a passé une commande → serveur
    ORDER_TRANSFERRED,  // Le serveur a transféré la commande → cuisinier
    ORDER_PREPARING,    // La commande est en préparation → serveur et client (suivi temps réel)
    ORDER_COMPLETED,    // La commande est prête → serveur et client (suivi temps réel)
    ORDER_CANCELLED,    // Commande ou plat annulé → client
    CALL_RECEIVED,      // Un client appelle le serveur (bip) → serveur
    CALL_ACKNOWLEDGED,  // Le serveur a pris l'appel en charge → client
    MENU_PROPOSED,      // Le cuisinier propose une modification du menu → admin
    MENU_REVIEWED,      // L'admin a validé ou rejeté la proposition → cuisinier qui l'a faite
    MENU_UPDATED        // Le menu a changé (modification admin, proposition approuvée, plat indisponible) → serveurs et cuisiniers
}
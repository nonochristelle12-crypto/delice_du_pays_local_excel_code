package com.lesdelicesdupays.backend.service.interfaces;

import java.util.List;
import java.util.UUID;

import com.lesdelicesdupays.backend.dto.request.OpenSessionRequest;
import com.lesdelicesdupays.backend.dto.response.ClientSessionResponse;
import com.lesdelicesdupays.backend.dto.response.OpenSessionResponse;

/**
 * Contrat de gestion des sessions client (une session = un client à une table).
 */
public interface ClientSessionService {

    /**
     * Ouvre une session sur la table dont le numéro est donné (saisi à la main ou lu dans le QR code).
     * Génère un jeton aléatoire non devinable, renvoyé une seule fois.
     * Erreurs : RESOURCE_NOT_FOUND (table inconnue), TABLE_INACTIVE (table désactivée).
     */
    OpenSessionResponse openSession(OpenSessionRequest request);

    /**
     * Authentifie un client par son jeton et met à jour sa dernière activité.
     * Erreur : UNAUTHORIZED si le jeton est inconnu ou si la session est fermée (fermée ou expirée).
     * @param token jeton reçu dans la requête
     * @return session du client
     */
    ClientSessionResponse authenticate(String token);

    /**
     * Liste les sessions actives, pour l'écran « clients connectés » du serveur.
     * @param tableId filtre sur une table, ou null pour toute la salle
     */
    List<ClientSessionResponse> listActiveSessions(UUID tableId);

    /**
     * Valide le paiement : ferme la session (le paiement a lieu hors application).
     * Erreurs : RESOURCE_NOT_FOUND, BUSINESS_RULE_VIOLATION si la session est déjà fermée.
     */
    ClientSessionResponse validatePayment(UUID sessionId);

    /**
     * Réinitialise manuellement une session : même effet de fermeture, à l'initiative du serveur.
     * Les commandes déjà passées restent dans l'historique.
     */
    ClientSessionResponse resetSession(UUID sessionId);

    /**
     * Ferme les sessions actives sans activité depuis plus d'1 h (appelée par une tâche planifiée).
     * @return nombre de sessions fermées
     */
    int closeInactiveSessions();
}
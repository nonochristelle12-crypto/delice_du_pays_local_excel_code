package com.lesdelicesdupays.backend.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.lesdelicesdupays.backend.enums.MenuEntityType; // Type d'élément concerné (DISH, OPTION, CATEGORY)
import com.lesdelicesdupays.backend.enums.ProposalAction; // Action demandée (CREATE, UPDATE, DELETE)
import com.lesdelicesdupays.backend.enums.ProposalStatus; // États d'une proposition (PENDING, PUBLISHED, REJECTED)

/**
 * Proposition de modification du menu soumise par un cuisinier et validée ou rejetée par l'admin.
 * Associations : User(cuisinier) 1—N MenuProposal (propose), User(admin) 0..1—N MenuProposal (valide / rejette).
 */
@Document(collection = "menu_proposals")
public class MenuProposal extends SyncDocument {

    private ProposalAction action; // Ce qui est demandé : créer, modifier ou supprimer

    private MenuEntityType entityType; // Sur quel type d'élément porte la demande : plat, option ou catégorie

    private UUID targetId; // Id de l'élément à modifier ou supprimer (null pour une création)

    private Map<String, Object> payload; // Contenu proposé (ex : nouveau nom et nouveau prix), stocké tel quel dans le document

    @Indexed // Index sur status : accélère le filtre "les propositions en attente"
    private ProposalStatus status = ProposalStatus.PENDING; // État de la proposition, PENDING par défaut

    private String rejectionReason; // Motif du rejet (obligatoire quand status = REJECTED)

    @Indexed // Index sur proposedBy : accélère la recherche "les propositions d'un cuisinier"
    private UUID proposedBy; // Référence vers le cuisinier qui propose (User)

    private UUID reviewedBy; // Référence vers l'admin qui a validé ou rejeté (User), null tant que la proposition est en attente

    private Instant submittedAt = Instant.now(); // Date de soumission

    private Instant reviewedAt; // Date de la décision de l'admin (null tant que la proposition est en attente)

    public MenuProposal() { // Constructeur sans paramètre : OBLIGATOIRE pour Spring Data
    }

    public MenuProposal(ProposalAction action, MenuEntityType entityType, UUID targetId, Map<String, Object> payload, UUID proposedBy) { // Constructeur pratique (fixtures, tests)
        this.action = action; // Range l'action
        this.entityType = entityType; // Range le type d'élément
        this.targetId = targetId; // Range l'id de la cible
        this.payload = payload; // Range le contenu proposé
        this.proposedBy = proposedBy; // Range l'id du cuisinier
    }

    public ProposalAction getAction() { // Getter de l'action
        return action; // Renvoie l'action
    }

    public void setAction(ProposalAction action) { // Setter de l'action
        this.action = action; // Affecte l'action
    }

    public MenuEntityType getEntityType() { // Getter du type d'élément
        return entityType; // Renvoie le type
    }

    public void setEntityType(MenuEntityType entityType) { // Setter du type d'élément
        this.entityType = entityType; // Affecte le type
    }

    public UUID getTargetId() { // Getter de l'id de la cible
        return targetId; // Renvoie l'id
    }

    public void setTargetId(UUID targetId) { // Setter de l'id de la cible
        this.targetId = targetId; // Affecte l'id
    }

    public Map<String, Object> getPayload() { // Getter du contenu proposé
        return payload; // Renvoie le contenu
    }

    public void setPayload(Map<String, Object> payload) { // Setter du contenu proposé
        this.payload = payload; // Affecte le contenu
    }

    public ProposalStatus getStatus() { // Getter du statut
        return status; // Renvoie le statut
    }

    public void setStatus(ProposalStatus status) { // Setter du statut
        this.status = status; // Affecte le statut
    }

    public String getRejectionReason() { // Getter du motif de rejet
        return rejectionReason; // Renvoie le motif
    }

    public void setRejectionReason(String rejectionReason) { // Setter du motif de rejet
        this.rejectionReason = rejectionReason; // Affecte le motif
    }

    public UUID getProposedBy() { // Getter du cuisinier
        return proposedBy; // Renvoie l'id
    }

    public void setProposedBy(UUID proposedBy) { // Setter du cuisinier
        this.proposedBy = proposedBy; // Affecte l'id
    }

    public UUID getReviewedBy() { // Getter de l'admin qui a décidé
        return reviewedBy; // Renvoie l'id
    }

    public void setReviewedBy(UUID reviewedBy) { // Setter de l'admin qui a décidé
        this.reviewedBy = reviewedBy; // Affecte l'id
    }

    public Instant getSubmittedAt() { // Getter de la date de soumission
        return submittedAt; // Renvoie la date
    }

    public void setSubmittedAt(Instant submittedAt) { // Setter de la date de soumission
        this.submittedAt = submittedAt; // Affecte la date
    }

    public Instant getReviewedAt() { // Getter de la date de décision
        return reviewedAt; // Renvoie la date
    }

    public void setReviewedAt(Instant reviewedAt) { // Setter de la date de décision
        this.reviewedAt = reviewedAt; // Affecte la date
    }
}
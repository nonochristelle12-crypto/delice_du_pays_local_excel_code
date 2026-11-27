import { useEffect, useRef } from 'react';

/**
 * Boîte de confirmation modale, réutilisable pour les actions sensibles.
 * Aucune logique métier : elle se contente de rendre l'état fourni.
 */
export default function ConfirmDialog({
  ouvert,
  titre,
  icone = 'swap_horiz',
  children,
  libelleConfirmer = 'Confirmer',
  libelleAnnuler = 'Annuler',
  onConfirmer,
  onAnnuler,
}) {
  const boutonConfirmer = useRef(null);

  useEffect(() => {
    if (!ouvert) return undefined;

    boutonConfirmer.current?.focus();

    function fermerAvecEchap(evenement) {
      if (evenement.key === 'Escape') onAnnuler();
    }

    const overflowInitial = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    window.addEventListener('keydown', fermerAvecEchap);

    return () => {
      document.body.style.overflow = overflowInitial;
      window.removeEventListener('keydown', fermerAvecEchap);
    };
  }, [ouvert, onAnnuler]);

  if (!ouvert) return null;

  return (
    <div
      className="modal-backdrop"
      onMouseDown={(evenement) => {
        if (evenement.target === evenement.currentTarget) onAnnuler();
      }}
    >
      <div
        className="confirm-dialog"
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="confirm-dialog-titre"
        aria-describedby="confirm-dialog-message"
      >
        <span
          className="material-symbols-outlined confirm-dialog__icon"
          aria-hidden="true"
        >
          {icone}
        </span>
        <h3 className="confirm-dialog__title" id="confirm-dialog-titre">
          {titre}
        </h3>
        <div className="confirm-dialog__message" id="confirm-dialog-message">
          {children}
        </div>
        <div className="confirm-dialog__actions">
          <button
            type="button"
            className="btn btn--secondary"
            onClick={onAnnuler}
          >
            {libelleAnnuler}
          </button>
          <button
            type="button"
            className="btn btn--primary"
            onClick={onConfirmer}
            ref={boutonConfirmer}
          >
            {libelleConfirmer}
          </button>
        </div>
      </div>
    </div>
  );
}

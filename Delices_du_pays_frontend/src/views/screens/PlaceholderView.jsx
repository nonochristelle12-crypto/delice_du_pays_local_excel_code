/**
 * Écran temporaire affiché pour les étapes qui seront construites ensuite.
 * Il permet de valider la navigation sans brancher de backend.
 */
export default function PlaceholderView({ titre, message, onRetour }) {
  return (
    <div className="screen placeholder-screen">
      <div className="placeholder-card">
        <span
          className="material-symbols-outlined placeholder-card__icon"
          aria-hidden="true"
        >
          construction
        </span>
        <span className="eyebrow">Prochaine étape</span>
        <h2 className="page-title">{titre}</h2>
        <p className="placeholder-card__message">{message}</p>
        <button
          type="button"
          className="btn btn--secondary btn--block"
          onClick={onRetour}
        >
          <span className="material-symbols-outlined" aria-hidden="true">
            arrow_back
          </span>
          <span>Revenir à la sélection de table</span>
        </button>
      </div>
    </div>
  );
}

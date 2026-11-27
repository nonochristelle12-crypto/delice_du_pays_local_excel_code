/**
 * Notification transitoire (confirmation, appel serveur…).
 */
export default function Toast({ toast, onFermer }) {
  if (!toast) return null;

  return (
    <div className="toast" role="status" aria-live="polite">
      <div className="toast__inner">
        <span className="material-symbols-outlined toast__icon" aria-hidden="true">
          verified
        </span>
        <div className="toast__content">
          <p className="toast__message">{toast.message}</p>
          <p className="toast__hint">Service attentionné</p>
        </div>
        <button
          type="button"
          className="toast__close"
          onClick={onFermer}
          aria-label="Fermer la notification"
        >
          <span className="material-symbols-outlined" aria-hidden="true">
            close
          </span>
        </button>
      </div>
    </div>
  );
}

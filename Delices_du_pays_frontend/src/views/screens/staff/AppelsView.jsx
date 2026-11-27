import '../../../styles/screens/service-appels.css';

/**
 * Fil des appels serveur, du plus ancien au plus récent.
 * Vue pure : les appels et l'action d'acquittement viennent du contrôleur.
 */
export default function AppelsView({ appels, onMarquerVu }) {
  return (
    <div className="appels-feed">
      <div className="appels-intro">
        <span className="appels-intro__titre">Appels en cours</span>
        <span className="appels-intro__compte">
          {appels.length} appel{appels.length > 1 ? 's' : ''}
        </span>
      </div>

      {appels.length === 0 ? (
        <section className="appels-vide" aria-label="Aucun appel en attente">
          <span className="appels-vide__icone" aria-hidden="true">
            <span className="material-symbols-outlined">
              sentiment_satisfied
            </span>
          </span>
          <h2 className="appels-vide__titre">Tous les appels sont traités</h2>
          <p className="appels-vide__texte">
            Aucun convive en attente. Excellent service !
          </p>
        </section>
      ) : (
        <ul className="appels-liste">
          {appels.map((appel) => (
            <li
              className={`appel-card appel-card--${appel.urgence}`}
              key={appel.id}
            >
              <div className="appel-card__head">
                <div className="appel-card__identite">
                  <h2 className="appel-card__table">Table {appel.numero}</h2>
                  <p className="appel-card__meta">
                    {appel.nom}
                    {appel.serveur ? ` · ${appel.serveur}` : ''}
                  </p>
                </div>

                <span
                  className={`appel-card__temps appel-card__temps--${appel.urgence}`}
                >
                  <span className="appel-card__dot" aria-hidden="true" />
                  {appel.temps}
                </span>
              </div>

              <div className="appel-card__message">
                <p>{appel.message}</p>
              </div>

              <button
                type="button"
                className="appel-card__action"
                onClick={() => onMarquerVu(appel.id)}
              >
                <span className="material-symbols-outlined" aria-hidden="true">
                  visibility
                </span>
                <span>Marquer comme vu</span>
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

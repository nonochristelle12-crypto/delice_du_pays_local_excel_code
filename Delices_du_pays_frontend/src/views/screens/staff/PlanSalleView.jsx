import { formatPrix } from '../../../models/platModel';

/**
 * Plan de salle du serveur : alerte d'appel, synthèse du service et
 * priorités immédiates. Composant de présentation pur.
 */
export default function PlanSalleView({
  priorites,
  synthese,
  appel,
  citation,
  onRepondreAppel,
  onVerifier,
  onEncaisser,
}) {
  return (
    <div className="plan-salle">
      {appel ? (
        <section className="plan-alerte" aria-label="Appel serveur en cours">
          <span className="plan-alerte__icone" aria-hidden="true">
            <span className="material-symbols-outlined">
              notifications_active
            </span>
          </span>

          <div className="plan-alerte__corps">
            <div className="plan-alerte__ligne">
              <strong className="plan-alerte__table">
                Table {appel.numero}
              </strong>
              <span className="plan-alerte__badge">{appel.titre}</span>
            </div>
            <p className="plan-alerte__texte">
              {appel.message} · {appel.temps}
            </p>
          </div>

          <button
            type="button"
            className="plan-alerte__action"
            onClick={() => onRepondreAppel(appel.id)}
          >
            Répondre
          </button>
        </section>
      ) : null}

      <section className="plan-synthese" aria-label="Synthèse du service">
        <div className="plan-synthese__item">
          <span className="plan-synthese__valeur">{synthese.actives}</span>
          <span className="plan-synthese__label">Actives</span>
        </div>
        <div className="plan-synthese__item">
          <span className="plan-synthese__valeur plan-synthese__valeur--amber">
            {synthese.enCuisine}
          </span>
          <span className="plan-synthese__label">En cuisine</span>
        </div>
        <div className="plan-synthese__item">
          <span className="plan-synthese__valeur plan-synthese__valeur--gold">
            {synthese.aEncaisser}
          </span>
          <span className="plan-synthese__label">À encaisser</span>
        </div>
      </section>

      <div className="plan-section__head">
        <h2 className="plan-section__titre">Priorités de salle</h2>
        <span className="plan-section__compte">
          {priorites.length} table{priorites.length > 1 ? 's' : ''}
        </span>
      </div>

      <ul className="plan-priorites">
        {priorites.map((priorite) => (
          <li
            className={`plan-table plan-table--${priorite.statut}`}
            key={priorite.numero}
          >
            <div className="plan-table__head">
              <div className="plan-table__identite">
                <div className="plan-table__ligne">
                  <h3 className="plan-table__numero">
                    Table {priorite.numero}
                  </h3>
                  <span
                    className={`plan-table__dot plan-table__dot--${priorite.statut}`}
                    aria-hidden="true"
                  />
                </div>
                <p className="plan-table__meta">
                  {priorite.nom} · {priorite.convives} convives
                </p>
              </div>

              <div className="plan-table__montant">
                {priorite.total ? (
                  <span className="plan-table__prix">
                    {formatPrix(priorite.total)}{' '}
                    <small className="plan-table__devise">FCFA</small>
                  </span>
                ) : null}
                <span
                  className={`plan-table__badge plan-table__badge--${priorite.statut}`}
                >
                  {priorite.badge}
                </span>
              </div>
            </div>

            <div className="plan-table__foot">
              <div className="plan-table__detail">
                <span
                  className="material-symbols-outlined"
                  aria-hidden="true"
                >
                  {priorite.icone}
                </span>
                <span>{priorite.detail}</span>
              </div>

              {priorite.action ? (
                <button
                  type="button"
                  className={`plan-table__action plan-table__action--${priorite.statut}`}
                  onClick={() =>
                    priorite.statut === 'a_verifier'
                      ? onVerifier(priorite.numero)
                      : onEncaisser(priorite.numero)
                  }
                >
                  {priorite.action}
                </button>
              ) : (
                <span className="plan-table__sans-action">
                  Pas d'action requise
                </span>
              )}
            </div>
          </li>
        ))}
      </ul>

      <p className="plan-citation">{citation}</p>
    </div>
  );
}

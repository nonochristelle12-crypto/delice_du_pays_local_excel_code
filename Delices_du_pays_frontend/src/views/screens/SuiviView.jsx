import '../../styles/screens/suivi.css';
import { formatPrix } from '../../models/platModel';

function detailArticle(article) {
  const elements = [];

  if (article.type === 'boisson') {
    elements.push('Bien frais');
  } else {
    if (article.accompagnement) elements.push(article.accompagnement);
    if (article.piment) elements.push(`Piment ${article.piment.toLowerCase()}`);
  }

  (article.options ?? []).forEach((option) => {
    elements.push(
      option.extraPrix > 0
        ? `${option.nom} (+${formatPrix(option.extraPrix)} FCFA)`
        : option.nom,
    );
  });

  return elements.join(' · ') || 'Sans préférence';
}

function statutArticle(article, etapeCourante) {
  if (article.type === 'boisson') {
    return {
      libelle: etapeCourante >= 3 ? 'Au bar — Servi' : 'Au bar — Prêt',
      ton: 'sage',
    };
  }

  if (etapeCourante <= 1) return { libelle: 'En attente', ton: 'muted' };
  if (etapeCourante >= 3) return { libelle: 'Servi', ton: 'sage' };
  return { libelle: 'En préparation', ton: 'amber' };
}

function cleTicket(commande) {
  return `${commande.numero}-${commande.creeeLe}`;
}

function EtatVide({ onParcourirMenu }) {
  return (
    <section className="suivi-vide" aria-labelledby="titre-suivi-vide">
      <span className="suivi-vide__icon" aria-hidden="true">
        <span className="material-symbols-outlined">concierge</span>
      </span>
      <span className="eyebrow eyebrow--gold">Suivi de commande</span>
      <h2 className="page-title" id="titre-suivi-vide">
        Aucune commande en cours
      </h2>
      <p className="suivi-vide__text">
        Passez commande depuis la carte : vous suivrez ici chaque étape, de la
        validation en salle jusqu’au service à votre table.
      </p>
      <button
        type="button"
        className="btn btn--primary btn--block"
        onClick={onParcourirMenu}
      >
        <span className="material-symbols-outlined" aria-hidden="true">
          restaurant_menu
        </span>
        <span>Découvrir le menu</span>
      </button>
    </section>
  );
}

/**
 * Un ticket de la file : identité, progression et détail des plats. Vue
 * pure, alimentée par le contrôleur.
 */
function TicketCommande({
  commande,
  suivi,
  onAnnuler,
  annulationEnCours = false,
}) {
  const cle = cleTicket(commande);
  const nombreArticles = commande.articles.length;

  return (
    <li className="suivi-ticket">
      <section className="suivi-hero" aria-labelledby={`titre-ticket-${cle}`}>
        <span className="suivi-hero__glow" aria-hidden="true" />

        <div className="suivi-hero__top">
          <h3 className="suivi-hero__title" id={`titre-ticket-${cle}`}>
            Ticket #{commande.numero}
          </h3>
          <span className="suivi-hero__time">Lancée à {suivi.lanceeLe}</span>
        </div>
      </section>

      {suivi.annulee ? (
        <section className="suivi-annulee" role="status">
          <span className="suivi-annulee__icon" aria-hidden="true">
            <span className="material-symbols-outlined">cancel</span>
          </span>
          <div>
            <h4 className="suivi-annulee__title">Commande annulée</h4>
            <p className="suivi-annulee__text">
              {suivi.motifAnnulation ||
                'Cette commande a été annulée. Aucun plat ne sera préparé.'}
            </p>
          </div>
        </section>
      ) : (
        <section
          className="suivi-progress"
          aria-labelledby={`titre-progression-${cle}`}
        >
          <header className="suivi-progress__head">
            <h4
              className="suivi-progress__title"
              id={`titre-progression-${cle}`}
            >
              Progression du service
            </h4>
            <span className="suivi-progress__badge">
              {suivi.progressionLabel}
            </span>
          </header>

          <ol className="suivi-timeline">
            {suivi.etapes.map((etape) => (
              <li
                className={`suivi-step suivi-step--${etape.statut}`}
                key={etape.numero}
              >
                <span className="suivi-step__marker" aria-hidden="true">
                  <span className="material-symbols-outlined">
                    {etape.icone}
                  </span>
                </span>

                <div className="suivi-step__body">
                  <div className="suivi-step__head">
                    <span className="suivi-step__title">
                      {etape.numero}. {etape.titre}
                    </span>
                    {etape.libelle ? (
                      <span className="suivi-step__badge">
                        {etape.libelle}
                      </span>
                    ) : null}
                  </div>

                  <p className="suivi-step__text">{etape.description}</p>

                  {etape.estimation ? (
                    <span className="suivi-step__eta">
                      <span
                        className="material-symbols-outlined"
                        aria-hidden="true"
                      >
                        schedule
                      </span>
                      {etape.estimation}
                    </span>
                  ) : null}
                </div>
              </li>
            ))}
          </ol>

          {suivi.annulable ? (
            <div className="suivi-cancel">
              <button
                type="button"
                className="suivi-cancel__btn"
                onClick={() => onAnnuler(commande.id)}
                disabled={annulationEnCours}
                aria-busy={annulationEnCours}
              >
                <span className="material-symbols-outlined" aria-hidden="true">
                  {annulationEnCours ? 'hourglass_top' : 'cancel'}
                </span>
                <span>
                  {annulationEnCours
                    ? 'Annulation en cours…'
                    : 'Annuler la commande'}
                </span>
              </button>
              <p className="suivi-cancel__hint">
                Possible uniquement tant que le serveur n&apos;a pas validé la
                commande.
              </p>
            </div>
          ) : null}
        </section>
      )}

      <details className="suivi-details">
        <summary className="suivi-details__summary">
          <span className="suivi-details__label">
            <span className="material-symbols-outlined" aria-hidden="true">
              lunch_dining
            </span>
            <span>
              Détail des plats ({nombreArticles} article
              {nombreArticles > 1 ? 's' : ''})
            </span>
          </span>
          <span
            className="material-symbols-outlined suivi-details__chevron"
            aria-hidden="true"
          >
            expand_more
          </span>
        </summary>

        <div className="suivi-details__body">
          <ul className="suivi-articles">
            {commande.articles.map((article, index) => {
              const statut =
                suivi.annulee || article.annule
                  ? { libelle: 'Annulé', ton: 'muted' }
                  : statutArticle(article, suivi.etapeCourante);

              return (
                <li
                  className="suivi-article"
                  key={article.ligneId ?? `${article.id}-${index}`}
                >
                  <div className="suivi-article__media">
                    <img
                      src={article.image}
                      alt={article.nom}
                      loading="lazy"
                    />
                  </div>

                  <div className="suivi-article__body">
                    <div className="suivi-article__head">
                      <h5 className="suivi-article__name">
                        {article.quantite} × {article.nom}
                      </h5>
                      <span className="suivi-article__price">
                        {formatPrix(article.total)} FCFA
                      </span>
                    </div>

                    <p className="suivi-article__options">
                      {detailArticle(article)}
                    </p>

                    {article.note ? (
                      <p className="suivi-article__note">{article.note}</p>
                    ) : null}

                    <span
                      className={`suivi-article__status suivi-article__status--${statut.ton}`}
                    >
                      <span
                        className="suivi-article__dot"
                        aria-hidden="true"
                      />
                      {statut.libelle}
                    </span>
                  </div>
                </li>
              );
            })}
          </ul>

          {commande.note ? (
            <p className="suivi-details__note">
              <span>Note pour la cuisine</span>
              {commande.note}
            </p>
          ) : null}

          <div className="suivi-details__total">
            <span>Total commande</span>
            <strong>
              {formatPrix(commande.total)} <span>FCFA</span>
            </strong>
          </div>
        </div>
      </details>
    </li>
  );
}

/**
 * Écran 6 — Suivi. Vue pure : la file de tickets et leurs progressions sont
 * préparées par le contrôleur et le modèle.
 */
export default function SuiviView({
  tickets,
  annulationEnCours = null,
  erreurCommande = '',
  onAnnulerCommande,
  onParcourirMenu,
}) {
  if (!tickets || tickets.length === 0) {
    return (
      <div className="screen suivi-screen">
        <EtatVide onParcourirMenu={onParcourirMenu} />
      </div>
    );
  }

  const commandesActives = tickets.filter(
    (ticket) => !ticket.suivi.annulee && ticket.suivi.etapeCourante < 3,
  ).length;

  return (
    <div className="screen suivi-screen">
      <header className="suivi-head">
        <span className="eyebrow eyebrow--gold">Suivi de commande</span>
        <h2 className="page-title">Vos commandes</h2>
        <p className="suivi-head__text">
          {commandesActives} commande{commandesActives > 1 ? 's' : ''} en cours ·
          Table {tickets[0].commande.table.numero}
        </p>
      </header>

      {erreurCommande ? (
        <p className="session-alert" role="alert">
          <span className="material-symbols-outlined" aria-hidden="true">
            error
          </span>
          {erreurCommande}
        </p>
      ) : null}

      <ol className="suivi-tickets">
        {tickets.map((ticket) => (
          <TicketCommande
            key={cleTicket(ticket.commande)}
            commande={ticket.commande}
            suivi={ticket.suivi}
            onAnnuler={onAnnulerCommande}
            annulationEnCours={annulationEnCours === ticket.commande.id}
          />
        ))}
      </ol>
    </div>
  );
}

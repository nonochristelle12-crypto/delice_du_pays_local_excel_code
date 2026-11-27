/**
 * Ticket du KDS : carte d'une commande à préparer (table, minuteur,
 * articles, consignes) et bouton d'avancement. Vue pure : tout ce qui
 * s'affiche vient du modèle, l'action vient du contrôleur.
 */
export default function KdsTicket({ ticket, onAction }) {
  const { minuteur, action } = ticket;

  return (
    <article
      className={`kds-ticket kds-ticket--${ticket.colonne}${
        ticket.urgent ? ' kds-ticket--urgent' : ''
      }`}
    >
      <span className="kds-ticket__liseret" aria-hidden="true" />

      <header className="kds-ticket__entete">
        <div className="kds-ticket__identite">
          <div className="kds-ticket__table-ligne">
            <span className="kds-ticket__table">Table {ticket.numero}</span>
            {ticket.urgent ? (
              <span className="kds-ticket__badge-urgent">URGENT</span>
            ) : null}
          </div>
          <span className="kds-ticket__salle">
            {ticket.couverts} couvert{ticket.couverts > 1 ? 's' : ''} •{' '}
            {ticket.salle}
          </span>
        </div>

        <div className="kds-ticket__temps">
          <span
            className={`kds-ticket__minuteur kds-ticket__minuteur--${minuteur.ton}`}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              {minuteur.icone}
            </span>
            {minuteur.texte}
          </span>
          <span className="kds-ticket__ref">#{ticket.id}</span>
        </div>
      </header>

      <ul className="kds-ticket__articles">
        {ticket.articles.map((article) => (
          <li key={article.id} className="kds-article">
            <span className="kds-article__quantite">{article.quantite}x</span>
            <div className="kds-article__corps">
              <span className="kds-article__nom">{article.nom}</span>
              {article.detail ? (
                <span className="kds-article__detail">{article.detail}</span>
              ) : null}
              {article.alerte ? (
                <span
                  className={`kds-article__alerte kds-article__alerte--${article.alerte.ton}`}
                >
                  {article.alerte.texte}
                </span>
              ) : null}
            </div>
          </li>
        ))}
      </ul>

      {action ? (
        <button
          type="button"
          className={`kds-action kds-action--${action.ton}`}
          onClick={() => onAction(ticket.id)}
        >
          <span className="material-symbols-outlined" aria-hidden="true">
            {action.icone}
          </span>
          {action.libelle}
        </button>
      ) : null}
    </article>
  );
}

import '../../styles/screens/commande.css';
import { formatPrix } from '../../models/platModel';

function pucesArticle(article) {
  const puces = [];

  if (article.type === 'boisson') {
    puces.push({ texte: 'Bien frais' });
  } else {
    if (article.accompagnement) {
      puces.push({ texte: article.accompagnement });
    }
    if (article.piment) {
      puces.push({ texte: `Piment ${article.piment.toLowerCase()}` });
    }
  }

  (article.options ?? []).forEach((option) => {
    puces.push({
      texte:
        option.extraPrix > 0
          ? `${option.nom} +${formatPrix(option.extraPrix)} FCFA`
          : option.nom,
      estOption: true,
    });
  });

  if (article.note) {
    puces.push({ texte: article.note, estNote: true });
  }

  return puces;
}

function ArticleCommande({ article, onIncrementer, onDecrementer, onSupprimer }) {
  return (
    <article className="commande-item">
      <div className="commande-item__media">
        <img src={article.image} alt={article.nom} loading="lazy" />
      </div>

      <div className="commande-item__body">
        <div className="commande-item__head">
          <h3 className="commande-item__title" title={article.nom}>
            {article.nom}
          </h3>
          <button
            type="button"
            className="commande-item__delete"
            onClick={() => onSupprimer(article.ligneId)}
            aria-label={`Supprimer ${article.nom} de la commande`}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              delete
            </span>
          </button>
        </div>

        <div className="commande-item__options">
          {pucesArticle(article).map((puce, index) => (
            <span
              className={`commande-item__chip${
                puce.estNote
                  ? ' commande-item__chip--note'
                  : puce.estOption
                    ? ' commande-item__chip--option'
                    : ''
              }`}
              key={`${article.ligneId}-${index}`}
              title={puce.texte}
            >
              {puce.texte}
            </span>
          ))}
        </div>

        <div className="commande-item__foot">
          <span className="commande-item__price">
            {formatPrix(article.total)} <span>FCFA</span>
          </span>

          <div
            className="commande-qty"
            role="group"
            aria-label={`Quantité pour ${article.nom}`}
          >
            <button
              type="button"
              className="commande-qty__btn"
              onClick={() => onDecrementer(article.ligneId)}
              aria-label={`Retirer une portion de ${article.nom}`}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                remove
              </span>
            </button>

            <span className="commande-qty__value" aria-live="polite">
              {article.quantite}
            </span>

            <button
              type="button"
              className="commande-qty__btn commande-qty__btn--plus"
              onClick={() => onIncrementer(article.ligneId)}
              aria-label={`Ajouter une portion de ${article.nom}`}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                add
              </span>
            </button>
          </div>
        </div>
      </div>
    </article>
  );
}

/**
 * Écran 5 — Commande. Vue pure : le panier, la note et l'envoi sont
 * orchestrés par le contrôleur.
 */
export default function CommandeView({
  articles,
  total,
  note,
  envoiEnCours = false,
  erreurEnvoi = '',
  onChangerNote,
  onIncrementer,
  onDecrementer,
  onSupprimer,
  onEnvoyer,
  onParcourirMenu,
}) {
  const vide = articles.length === 0;
  const nombreArticles = articles.length;

  return (
    <div className="screen commande-screen">
      <header className="commande-hero">
        <span className="eyebrow eyebrow--gold">Récapitulatif en cours</span>
        <h2 className="commande-hero__title">Votre Commande</h2>
      </header>

      {erreurEnvoi ? (
        <p className="session-alert" role="alert">
          <span className="material-symbols-outlined" aria-hidden="true">
            error
          </span>
          {erreurEnvoi}
        </p>
      ) : null}

      {vide ? (
        <section className="commande-empty" aria-labelledby="titre-vide">
          <span className="commande-empty__icon" aria-hidden="true">
            <span className="material-symbols-outlined">shopping_bag</span>
          </span>
          <h3 className="commande-empty__title" id="titre-vide">
            Votre commande est vide
          </h3>
          <p className="commande-empty__text">
            Parcourez la carte et composez votre repas : vos plats et vos
            préférences apparaîtront ici.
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
      ) : (
        <>
          <div className="commande-list-head">
            <span className="commande-list-head__label">
              {nombreArticles} article{nombreArticles > 1 ? 's' : ''}{' '}
              sélectionné{nombreArticles > 1 ? 's' : ''}
            </span>
            <span className="commande-list-head__brand">
              Les Délices du Pays
            </span>
          </div>

          <section
            className="commande-list"
            aria-label="Articles de la commande"
          >
            {articles.map((article) => (
              <ArticleCommande
                key={article.ligneId}
                article={article}
                onIncrementer={onIncrementer}
                onDecrementer={onDecrementer}
                onSupprimer={onSupprimer}
              />
            ))}
          </section>

          <section
            className="commande-note"
            aria-labelledby="titre-note-commande"
          >
            <div className="commande-note__head">
              <span className="material-symbols-outlined" aria-hidden="true">
                restaurant_menu
              </span>
              <label
                className="commande-note__title"
                htmlFor="note-commande"
                id="titre-note-commande"
              >
                Un mot pour la cuisine ou le serveur ?
              </label>
            </div>
            <p className="commande-note__hint">
              Précisez vos préférences de cuisson, intolérances, piment ou
              timing de service.
            </p>
            <div className="commande-note__field-wrap">
              <textarea
                id="note-commande"
                className="commande-note__field"
                rows="3"
                maxLength={240}
                value={note}
                onChange={(evenement) => onChangerNote(evenement.target.value)}
                placeholder="Ex : sauce piment servie séparément s'il vous plaît, cuisson du bar bien croustillante…"
              />
              <span className="commande-note__optional">Facultatif</span>
            </div>
          </section>

          <section className="commande-total" aria-label="Total de la commande">
            <span className="commande-total__label">Total</span>
            <span className="commande-total__value">
              {formatPrix(total)} <span>FCFA</span>
            </span>
          </section>

          <div className="commande-tray">
            <div className="commande-tray__inner">
              <button
                type="button"
                className="commande-submit"
                onClick={onEnvoyer}
                disabled={envoiEnCours}
                aria-busy={envoiEnCours}
              >
                <span className="commande-submit__main">
                  <span
                    className="material-symbols-outlined"
                    aria-hidden="true"
                  >
                    {envoiEnCours ? 'hourglass_top' : 'room_service'}
                  </span>
                  <span>
                    {envoiEnCours
                      ? 'Envoi en cours…'
                      : 'Envoyer la commande au serveur'}
                  </span>
                </span>
                <span className="commande-submit__hint">
                  {envoiEnCours
                    ? 'Le serveur enregistre votre commande'
                    : 'Le serveur valide puis transmet à la cuisine'}
                </span>
              </button>
            </div>
          </div>
        </>
      )}
    </div>
  );
}

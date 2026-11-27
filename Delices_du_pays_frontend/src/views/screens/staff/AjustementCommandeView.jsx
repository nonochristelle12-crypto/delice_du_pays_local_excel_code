import { formatPrix } from '../../../models/platModel';
import '../../../styles/screens/service-validation.css';

/**
 * Ajustement ou refus d'une commande avant son départ en cuisine.
 * Vue pure : les articles, le mode et le motif viennent du contrôleur.
 */
export default function AjustementCommandeView({
  commande,
  mode,
  motifRefus,
  detailsRefus,
  motifsRefus,
  onChangerMode,
  onChoisirMotif,
  onChangerDetails,
  onChangerQuantite,
  onSupprimerArticle,
  onBasculerRemplacement,
  onAjouterRemplacement,
  onValider,
  onRefuser,
  onRetour,
}) {
  if (!commande) {
    return (
      <section className="validation-vide" aria-label="Aucune commande">
        <span className="validation-vide__icone" aria-hidden="true">
          <span className="material-symbols-outlined">receipt_long</span>
        </span>
        <h2 className="validation-vide__titre">Aucune commande à ajuster</h2>
        <button
          type="button"
          className="staff-btn staff-btn--soft"
          onClick={onRetour}
        >
          <span className="material-symbols-outlined" aria-hidden="true">
            arrow_back
          </span>
          <span>Retour aux commandes</span>
        </button>
      </section>
    );
  }

  return (
    <div className="ajustement">
      <header className="ajustement-entete">
        <div className="ajustement-entete__ligne">
          <span className="ajustement-badge">
            <span className="material-symbols-outlined" aria-hidden="true">
              tune
            </span>
            Intervention service
          </span>
          <span className="ajustement-heure">
            Transmise à {commande.transmiseA}
          </span>
        </div>

        <h2 className="ajustement-entete__titre">Refus ou ajustement</h2>

        <div className="ajustement-entete__meta">
          <span className="ajustement-entete__table">
            Table {commande.numero}
          </span>
          <span aria-hidden="true">•</span>
          <span>{commande.convives} couverts</span>
          <span aria-hidden="true">•</span>
          <span className="ajustement-entete__id">#{commande.id}</span>
        </div>
      </header>

      <div
        className="ajustement-modes"
        role="tablist"
        aria-label="Mode d'intervention"
      >
        <button
          type="button"
          role="tab"
          aria-selected={mode === 'ajuster'}
          className={`ajustement-mode${mode === 'ajuster' ? ' is-active' : ''}`}
          onClick={() => onChangerMode('ajuster')}
        >
          <span className="material-symbols-outlined" aria-hidden="true">
            tune
          </span>
          <span>Ajuster</span>
        </button>

        <button
          type="button"
          role="tab"
          aria-selected={mode === 'refuser'}
          className={`ajustement-mode${mode === 'refuser' ? ' is-active' : ''}`}
          onClick={() => onChangerMode('refuser')}
        >
          <span className="material-symbols-outlined" aria-hidden="true">
            cancel
          </span>
          <span>Refuser</span>
        </button>
      </div>

      {mode === 'ajuster' ? (
        <>
          <section className="ajustement-section">
            <div className="validation-section__head">
              <h3 className="ajustement-section__titre">
                Articles commandés
                <span> ({commande.articles.length} ligne
                  {commande.articles.length > 1 ? 's' : ''})</span>
              </h3>
            </div>

            <div className="ajustement-liste">
              {commande.articles.map((article) => (
                <article className="ajustement-article" key={article.id}>
                  <span className="ajustement-article__visuel">
                    {article.image ? (
                      <img src={article.image} alt="" />
                    ) : (
                      <span className="material-symbols-outlined" aria-hidden="true">
                        restaurant
                      </span>
                    )}
                  </span>

                  <div className="ajustement-article__corps">
                    <h4 className="ajustement-article__nom">
                      {article.quantite > 1
                        ? `${article.quantite}x ${article.nom}`
                        : article.nom}
                    </h4>
                    <p className="ajustement-article__detail">
                      {article.detail}
                    </p>
                    <span className="ajustement-article__prix">
                      {formatPrix(article.prix * article.quantite)} FCFA
                    </span>
                    {article.remplacement ? (
                      <span className="ajustement-article__remplacement">
                        <span
                          className="material-symbols-outlined"
                          aria-hidden="true"
                        >
                          sync_alt
                        </span>
                        Remplacé par : {article.remplacement}
                      </span>
                    ) : null}
                  </div>

                  <div className="ajustement-article__droite">
                    <div className="ajustement-article__actions">
                      <button
                        type="button"
                        title="Modifier la garniture"
                        aria-label={`Modifier la garniture de ${article.nom}`}
                        onClick={() => onBasculerRemplacement(article.id)}
                      >
                        <span
                          className="material-symbols-outlined"
                          aria-hidden="true"
                        >
                          tune
                        </span>
                      </button>
                      <button
                        type="button"
                        className="ajustement-article__suppr"
                        title="Retirer l'article"
                        aria-label={`Retirer ${article.nom}`}
                        onClick={() => onSupprimerArticle(article.id)}
                      >
                        <span
                          className="material-symbols-outlined"
                          aria-hidden="true"
                        >
                          delete
                        </span>
                      </button>
                    </div>

                    <div className="ajustement-article__qte">
                      <button
                        type="button"
                        aria-label={`Diminuer la quantité de ${article.nom}`}
                        onClick={() => onChangerQuantite(article.id, -1)}
                      >
                        <span
                          className="material-symbols-outlined"
                          aria-hidden="true"
                        >
                          remove
                        </span>
                      </button>
                      <span>{article.quantite}</span>
                      <button
                        type="button"
                        aria-label={`Augmenter la quantité de ${article.nom}`}
                        onClick={() => onChangerQuantite(article.id, 1)}
                      >
                        <span
                          className="material-symbols-outlined"
                          aria-hidden="true"
                        >
                          add
                        </span>
                      </button>
                    </div>
                  </div>
                </article>
              ))}
            </div>

            <button
              type="button"
              className="ajustement-ajout"
              onClick={onAjouterRemplacement}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                add_circle
              </span>
              <span>Ajouter un met ou une garniture de remplacement</span>
            </button>
          </section>

          <div className="ajustement-total">
            <div>
              <span className="ajustement-total__label">
                Nouveau total estimé
              </span>
              <strong className="ajustement-total__montant">
                {formatPrix(commande.total)} FCFA
              </strong>
            </div>
            <span className="ajustement-sync">
              <span className="material-symbols-outlined" aria-hidden="true">
                sync
              </span>
              Synchronisé Table {commande.numero}
            </span>
          </div>

          <div className="ajustement-actions">
            <button
              type="button"
              className="staff-btn staff-btn--primary staff-btn--block ajustement-btn--valider"
              onClick={onValider}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                send
              </span>
              <span>Valider les ajustements & renvoyer</span>
            </button>

            <button
              type="button"
              className="ajustement-annuler"
              onClick={onRetour}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                arrow_back
              </span>
              <span>Annuler et revenir à la commande</span>
            </button>
          </div>
        </>
      ) : (
        <>
          <section className="ajustement-recap">
            <div>
              <span className="ajustement-recap__label">Commande concernée</span>
              <strong>
                {commande.nbArticles} article
                {commande.nbArticles > 1 ? 's' : ''} ·{' '}
                {formatPrix(commande.total)} FCFA
              </strong>
            </div>
            <span className="ajustement-recap__table">
              Table {commande.numero}
            </span>
          </section>

          <section className="ajustement-refus">
            <div className="validation-section__head">
              <h3 className="ajustement-section__titre">
                Motif du refus <span>(obligatoire)</span>
              </h3>
            </div>

            <div className="ajustement-motifs" role="radiogroup">
              {motifsRefus.map((motif) => {
                const actif = motif.id === motifRefus;

                return (
                  <label
                    key={motif.id}
                    className={`ajustement-motif${actif ? ' is-selected' : ''}`}
                  >
                    <input
                      type="radio"
                      name="motif-refus"
                      value={motif.id}
                      checked={actif}
                      onChange={() => onChoisirMotif(motif.id)}
                    />
                    <span className="ajustement-motif__pastille" aria-hidden="true" />
                    <span className="ajustement-motif__libelle">
                      {motif.libelle}
                    </span>
                  </label>
                );
              })}
            </div>

            <label className="ajustement-details">
              <span className="ajustement-details__label">
                Précisions pour la cuisine et le client
              </span>
              <textarea
                className="ajustement-details__zone"
                rows={4}
                value={detailsRefus}
                onChange={(evenement) => onChangerDetails(evenement.target.value)}
                placeholder="Expliquez la raison du refus…"
              />
            </label>

            <button
              type="button"
              className="staff-btn staff-btn--danger staff-btn--block ajustement-btn--refuser"
              onClick={onRefuser}
              disabled={!motifRefus}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                cancel
              </span>
              <span>Confirmer le refus avec motif</span>
            </button>

            <button
              type="button"
              className="ajustement-annuler"
              onClick={onRetour}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                arrow_back
              </span>
              <span>Annuler et revenir à la commande</span>
            </button>
          </section>
        </>
      )}
    </div>
  );
}

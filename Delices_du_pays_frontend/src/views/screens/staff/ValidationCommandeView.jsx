import { formatPrix } from '../../../models/platModel';
import '../../../styles/screens/service-validation.css';

/**
 * Vérification d'une commande avant transmission en cuisine.
 * Vue pure : la présence, le statut et les actions viennent du contrôleur.
 */
export default function ValidationCommandeView({
  commande,
  commandes = [],
  presence,
  onSelectionnerCommande,
  onBasculerPresence,
  onEnvoyer,
  onAjuster,
  onSupprimerSansClient,
  onRetourPlan,
}) {
  if (!commande) {
    return (
      <section className="validation-vide" aria-label="Aucune commande">
        <span className="validation-vide__icone" aria-hidden="true">
          <span className="material-symbols-outlined">receipt_long</span>
        </span>
        <h2 className="validation-vide__titre">Aucune commande à valider</h2>
        <p className="validation-vide__texte">
          Les nouvelles commandes des convives apparaîtront ici.
        </p>
        <button
          type="button"
          className="staff-btn staff-btn--soft"
          onClick={onRetourPlan}
        >
          <span className="material-symbols-outlined" aria-hidden="true">
            arrow_back
          </span>
          <span>Retour au plan de salle</span>
        </button>
      </section>
    );
  }

  const refusee = commande.statut === 'refusee';
  const envoyee =
    commande.statut === 'envoyee' || commande.statut === 'ajustee';

  return (
    <div className="validation">
      {commandes.length > 1 ? (
        <section className="validation-file" aria-label="Commandes en attente">
          <div className="validation-section__head">
            <span className="validation-section__titre">File d’attente</span>
            <span className="validation-file__compte">
              {commandes.length} commandes à valider
            </span>
          </div>

          <div className="validation-file__liste">
            {commandes.map((element) => {
              const active = element.id === commande.id;

              return (
                <button
                  key={element.id}
                  type="button"
                  className={`validation-file__item${
                    active ? ' is-active' : ''
                  }`}
                  aria-pressed={active}
                  onClick={() => onSelectionnerCommande(element.id)}
                >
                  <span className="validation-file__table">
                    Table {element.numero}
                  </span>
                  <span className="validation-file__meta">
                    #{element.id} · {element.nbArticles} art.
                  </span>
                  <span className="validation-file__total">
                    {formatPrix(element.total)} F
                  </span>
                </button>
              );
            })}
          </div>
        </section>
      ) : null}

      <header className="validation-entete">
        <div className="validation-entete__meta">
          <span className="validation-entete__id">#{commande.id}</span>
          <span
            className={`validation-entete__statut${
              refusee ? ' is-refusee' : ''
            }`}
          >
            {refusee ? 'Refusée' : envoyee ? 'En cuisine' : 'À valider'}
          </span>
        </div>

        <h2 className="validation-entete__table">Table {commande.numero}</h2>

        <div className="validation-entete__infos">
          <span className="validation-entete__info">
            <span className="material-symbols-outlined" aria-hidden="true">
              groups
            </span>
            {commande.convives} couverts
          </span>
          <span className="validation-entete__sep" aria-hidden="true" />
          <span className="validation-entete__info">
            <span className="material-symbols-outlined" aria-hidden="true">
              schedule
            </span>
            Arrivé {commande.arrivee}
          </span>
        </div>
      </header>

      {refusee ? (
        <section className="validation-refusee" aria-label="Commande refusée">
          <span className="validation-refusee__icone" aria-hidden="true">
            <span className="material-symbols-outlined">cancel</span>
          </span>
          <h3 className="validation-refusee__titre">Commande refusée</h3>
          <p className="validation-refusee__motif">
            {commande.motifRefus ?? 'Motif non précisé'}
          </p>
          {commande.detailsRefus ? (
            <p className="validation-refusee__details">
              {commande.detailsRefus}
            </p>
          ) : null}
          <button
            type="button"
            className="staff-btn staff-btn--soft"
            onClick={onRetourPlan}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              arrow_back
            </span>
            <span>Retour au plan de salle</span>
          </button>
        </section>
      ) : (
        <>
          <section className="validation-presence">
            <span className="validation-presence__icone" aria-hidden="true">
              <span className="material-symbols-outlined">
                {presence ? 'chair' : 'person_off'}
              </span>
            </span>

            <div className="validation-presence__corps">
              <strong className="validation-presence__titre">
                Convives installés à table
              </strong>
              <span className="validation-presence__texte">
                {presence
                  ? 'Présence confirmée par le serveur'
                  : 'Validation visuelle préalable requise'}
              </span>
            </div>

            <button
              type="button"
              role="switch"
              aria-checked={presence}
              aria-label="Confirmer la présence des convives"
              className={`validation-switch${presence ? ' is-on' : ''}`}
              onClick={onBasculerPresence}
            >
              <span className="validation-switch__knob" aria-hidden="true">
                {presence ? (
                  <span className="material-symbols-outlined">check</span>
                ) : null}
              </span>
            </button>
          </section>

          {envoyee ? (
            <section className="validation-succes" aria-label="Ticket en cuisine">
              <span className="material-symbols-outlined" aria-hidden="true">
                check_circle
              </span>
              <div>
                <strong>Ticket en cuisine</strong>
                <span>La brigade a reçu la commande.</span>
              </div>
            </section>
          ) : null}

          <section className="validation-composition">
            <div className="validation-section__head">
              <span className="validation-section__titre">
                Composition de la commande
              </span>
              <span className="validation-section__meta">
                {commande.nbArticles} sélection
                {commande.nbArticles > 1 ? 's' : ''}
              </span>
            </div>

            <div className="validation-carte">
              {commande.articles.map((article, index) => (
                <div className="validation-article__bloc" key={article.id}>
                  {index > 0 ? (
                    <div className="validation-sep" aria-hidden="true" />
                  ) : null}

                  <article className="validation-article">
                    <span className="validation-article__qte">
                      {article.quantite}
                    </span>

                    <div className="validation-article__corps">
                      <h3 className="validation-article__nom">{article.nom}</h3>
                      <p className="validation-article__detail">
                        {article.detail}
                      </p>
                      {article.remplacement ? (
                        <span className="validation-article__remplacement">
                          Remplacé par : {article.remplacement}
                        </span>
                      ) : null}
                    </div>

                    <span className="validation-article__prix">
                      {formatPrix(article.prix * article.quantite)} F
                    </span>
                  </article>
                </div>
              ))}

              {commande.note ? (
                <div className="validation-note">
                  <span className="material-symbols-outlined" aria-hidden="true">
                    edit_note
                  </span>
                  <div>
                    <span className="validation-note__label">
                      Consigne du client
                    </span>
                    <p className="validation-note__texte">
                      « {commande.note} »
                    </p>
                  </div>
                </div>
              ) : null}
            </div>
          </section>

          <section className="validation-total" aria-label="Total de la commande">
            <div>
              <span className="validation-total__label">
                Total net à valider
              </span>
              <span className="validation-total__detail">
                Taxes & service de salle inclus
              </span>
            </div>
            <span className="validation-total__montant">
              {formatPrix(commande.total)}{' '}
              <span className="validation-total__devise">FCFA</span>
            </span>
          </section>

          <section className="validation-actions">
            <button
              type="button"
              className={`validation-envoyer${
                envoyee ? ' is-done' : ''
              }`}
              onClick={onEnvoyer}
              disabled={envoyee}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                {envoyee ? 'check' : 'restaurant'}
              </span>
              <span>{envoyee ? 'Ticket en cuisine' : 'Envoyer en cuisine'}</span>
            </button>

            <button
              type="button"
              className="validation-ajuster"
              onClick={onAjuster}
              disabled={envoyee}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                tune
              </span>
              <span>Ajuster ou refuser la commande</span>
            </button>

            <button
              type="button"
              className="validation-supprimer"
              onClick={onSupprimerSansClient}
              disabled={presence || envoyee}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                person_off
              </span>
              <span>Aucun convive — supprimer la commande</span>
            </button>
          </section>
        </>
      )}
    </div>
  );
}

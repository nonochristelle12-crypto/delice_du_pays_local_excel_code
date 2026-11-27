import { formatPrix } from '../../../models/platModel';
import '../../../styles/screens/service-encaissement.css';

/**
 * Encaissement d'une table : total, moyen de règlement, rendu de monnaie
 * et détail des articles. Vue pure, les actions viennent du contrôleur.
 */
export default function EncaissementView({
  encaissement,
  tables = [],
  commande,
  moyensPaiement,
  moyenPaiement,
  montantRecu,
  montantsRapides,
  detailVisible,
  onSelectionnerTable,
  onChoisirMoyen,
  onChoisirMontant,
  onChangerMontant,
  onBasculerDetail,
  onConfirmer,
  onRetourPlan,
}) {
  if (!encaissement) {
    return (
      <section className="encaissement-vide" aria-label="Aucune addition">
        <span className="encaissement-vide__icone" aria-hidden="true">
          <span className="material-symbols-outlined">point_of_sale</span>
        </span>
        <h2 className="encaissement-vide__titre">Aucune addition en attente</h2>
        <p className="encaissement-vide__texte">
          Toutes les tables sont réglées. Le service peut continuer sereinement.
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

  const montant = Number(montantRecu) || 0;
  const rendu = montant - encaissement.total;
  const manque = montant > 0 && montant < encaissement.total;
  const especes = moyenPaiement === 'especes';

  return (
    <div className="encaissement">
      {tables.length > 1 ? (
        <section
          className="encaissement-file"
          aria-label="Additions en attente"
        >
          <div className="encaissement-section__head">
            <h3 className="encaissement-section__titre">
              Additions en attente
            </h3>
            <span className="encaissement-section__meta">
              {tables.length} tables
            </span>
          </div>

          <div className="encaissement-file__liste">
            {tables.map((table) => {
              const active = table.id === encaissement.id;

              return (
                <button
                  key={table.id}
                  type="button"
                  className={`encaissement-file__item${
                    active ? ' is-active' : ''
                  }`}
                  aria-pressed={active}
                  onClick={() => onSelectionnerTable(table.id)}
                >
                  <span className="encaissement-file__table">
                    Table {table.numero}
                  </span>
                  <span className="encaissement-file__meta">
                    {table.convives} couverts
                  </span>
                  <span className="encaissement-file__total">
                    {formatPrix(table.total)} F
                  </span>
                </button>
              );
            })}
          </div>
        </section>
      ) : null}

      <header className="encaissement-entete">
        <span className="encaissement-entete__eyebrow">Encaissement</span>
        <h2 className="encaissement-entete__titre">
          Règlement Table {encaissement.numero}
        </h2>
        <p className="encaissement-entete__meta">
          Note {encaissement.note} • {encaissement.convives} convives
        </p>
      </header>

      <section className="encaissement-total" aria-label="Total à encaisser">
        <span className="encaissement-total__label">Total à encaisser</span>
        <div className="encaissement-total__ligne">
          <strong className="encaissement-total__montant">
            {formatPrix(encaissement.total)}
          </strong>
          <span className="encaissement-total__devise">FCFA</span>
        </div>
        <span className="encaissement-total__statut">
          <span className="material-symbols-outlined" aria-hidden="true">
            check_circle
          </span>
          Commande servie et vérifiée
        </span>
      </section>

      <section className="encaissement-moyens" aria-label="Mode de règlement">
        <div className="encaissement-section__head">
          <h3 className="encaissement-section__titre">Mode de règlement</h3>
          <span className="encaissement-section__meta">Sélection requise</span>
        </div>

        <div className="encaissement-moyens__grille">
          {moyensPaiement.map((moyen) => {
            const actif = moyen.id === moyenPaiement;

            return (
              <button
                key={moyen.id}
                type="button"
                className={`encaissement-moyen${actif ? ' is-active' : ''}`}
                aria-pressed={actif}
                onClick={() => onChoisirMoyen(moyen.id)}
              >
                <span className="encaissement-moyen__icone" aria-hidden="true">
                  <span className="material-symbols-outlined">
                    {moyen.icone}
                  </span>
                </span>
                <span className="encaissement-moyen__libelle">
                  {moyen.libelle}
                </span>
                <span className="encaissement-moyen__detail">
                  {moyen.sousTitre}
                </span>
                {actif ? (
                  <span
                    className="encaissement-moyen__pastille"
                    aria-hidden="true"
                  />
                ) : null}
              </button>
            );
          })}
        </div>
      </section>

      {especes ? (
        <section className="encaissement-especes" aria-label="Rendu de monnaie">
          <label className="encaissement-especes__label" htmlFor="montant-recu">
            Montant reçu
          </label>
          <div className="encaissement-saisie">
            <input
              id="montant-recu"
              type="text"
              inputMode="numeric"
              pattern="[0-9]*"
              autoComplete="off"
              value={montantRecu}
              onChange={(evenement) => onChangerMontant(evenement.target.value)}
              placeholder={formatPrix(encaissement.total)}
            />
            <span>FCFA</span>
          </div>

          <div className="encaissement-raccourcis">
            {montantsRapides.map((montantRapide) => (
              <button
                key={montantRapide}
                type="button"
                className="encaissement-raccourci"
                onClick={() => onChoisirMontant(montantRapide)}
              >
                {formatPrix(montantRapide)}
              </button>
            ))}
          </div>

          {rendu >= 0 && montant > 0 ? (
            <div className="encaissement-rendu">
              <span>Rendu monnaie</span>
              <strong>{formatPrix(rendu)} FCFA</strong>
            </div>
          ) : null}

          {manque ? (
            <p className="encaissement-manque" role="status">
              Il manque {formatPrix(encaissement.total - montant)} FCFA.
            </p>
          ) : null}
        </section>
      ) : (
        <section className="encaissement-terminal" aria-label="Terminal de paiement">
          <span className="encaissement-terminal__icone" aria-hidden="true">
            <span className="material-symbols-outlined">contactless</span>
          </span>
          <div>
            <strong>En attente du terminal</strong>
            <span>Présentez le terminal au convive</span>
          </div>
        </section>
      )}

      <button
        type="button"
        className="encaissement-confirmer"
        onClick={onConfirmer}
      >
        <span className="material-symbols-outlined" aria-hidden="true">
          task_alt
        </span>
        <span>Confirmer l'encaissement & libérer la table</span>
      </button>

      <button
        type="button"
        className="encaissement-detail"
        onClick={onBasculerDetail}
        aria-expanded={detailVisible}
      >
        <span className="material-symbols-outlined" aria-hidden="true">
          receipt
        </span>
        <span>
          {detailVisible
            ? 'Masquer le détail des articles'
            : 'Voir le détail des articles ou imprimer'}
        </span>
      </button>

      {detailVisible && commande ? (
        <section className="encaissement-detail-articles" aria-label="Détail des articles">
          <div className="encaissement-detail-articles__head">
            <span>Commande #{commande.id}</span>
            <span>{commande.nbArticles} article{commande.nbArticles > 1 ? 's' : ''}</span>
          </div>

          {commande.articles.map((article) => (
            <div className="encaissement-detail-articles__ligne" key={article.id}>
              <span>
                {article.quantite > 1 ? `${article.quantite}x ` : ''}
                {article.nom}
              </span>
              <strong>{formatPrix(article.prix * article.quantite)} F</strong>
            </div>
          ))}

          <div className="encaissement-detail-articles__total">
            <span>Total</span>
            <strong>{formatPrix(commande.total)} FCFA</strong>
          </div>
        </section>
      ) : null}
    </div>
  );
}

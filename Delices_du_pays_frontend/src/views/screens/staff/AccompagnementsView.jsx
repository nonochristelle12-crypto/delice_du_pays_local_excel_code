import EnTeteDirection from '../../components/EnTeteDirection';
import '../../../styles/screens/accompagnements.css';
import { formatPrix } from '../../../models/platModel';

function CarteKpi({ libelle, icone, ton, valeur, suffixe, piedGauche, piedDroit }) {
  return (
    <div className="accomp-kpi">
      <div className="accomp-kpi__tete">
        <span className="accomp-kpi__libelle">{libelle}</span>
        <span
          className={`material-symbols-outlined accomp-kpi__icone accomp-kpi__icone--${ton}`}
          aria-hidden="true"
        >
          {icone}
        </span>
      </div>
      <div className="accomp-kpi__valeur-ligne">
        <span className={`accomp-kpi__valeur accomp-kpi__valeur--${ton}`}>
          {valeur}
        </span>
        <span className="accomp-kpi__suffixe">{suffixe}</span>
      </div>
      <div className="accomp-kpi__pied">
        <span>{piedGauche}</span>
        <span className={`accomp-kpi__pied-droit accomp-kpi__pied-droit--${ton}`}>
          {piedDroit}
        </span>
      </div>
    </div>
  );
}

function CarteAccompagnement({ item, onModifier, onBasculerRupture }) {
  return (
    <article
      className={`accomp-item${item.epuise ? ' is-epuise' : ''}${
        item.signature ? ' is-signature' : ''
      }`}
    >
      <div className="accomp-item__principal">
        <div className="accomp-item__vignette">
          <img
            className="accomp-item__image"
            src={item.image}
            alt={item.nom}
            loading="lazy"
          />
          <span
            className={`accomp-item__badge${
              item.nouveau ? ' accomp-item__badge--nouveau' : ''
            }`}
          >
            {item.badge}
          </span>
        </div>

        <div className="accomp-item__infos">
          <div className="accomp-item__titre-ligne">
            <h3 className="accomp-item__nom">{item.nom}</h3>
            {item.sousTitre ? (
              <span className="accomp-item__sous">({item.sousTitre})</span>
            ) : null}
            <span
              className={`accomp-item__etat accomp-item__etat--${item.statutTon}`}
            >
              <span className="accomp-item__pastille" aria-hidden="true" />
              {item.statutLibelle}
            </span>
          </div>

          <p className="accomp-item__desc">{item.description}</p>

          <div className="accomp-item__plats">
            <span className="accomp-item__plats-legende">
              {item.labelPlats} :
            </span>
            {item.platsAssocies.map((plat) => (
              <span key={plat} className="accomp-item__plat">
                {plat}
              </span>
            ))}
          </div>
        </div>
      </div>

      <div className="accomp-item__droite">
        <div className="accomp-item__prix-bloc">
          <span
            className={`accomp-item__prix accomp-item__prix--${item.prixTon}`}
          >
            {item.prixAffiche} FCFA
          </span>
          {item.note ? (
            <span className="accomp-item__prix-note">{item.note}</span>
          ) : null}
          {item.supplement ? (
            <span className="accomp-item__supplement">
              Supplément : +{formatPrix(item.supplement)} FCFA
            </span>
          ) : null}
        </div>

        <div className="accomp-item__actions">
          <button
            type="button"
            className="accomp-btn accomp-btn--modifier"
            onClick={() => onModifier(item.id)}
            aria-label={`Modifier ${item.nom}`}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              edit
            </span>
          </button>
          <button
            type="button"
            className={`accomp-btn accomp-btn--${item.action.ton}`}
            onClick={() => onBasculerRupture(item.id)}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              {item.action.icone}
            </span>
            {item.action.libelle}
          </button>
        </div>
      </div>
    </article>
  );
}

function PanneauCreation({ accompagnements }) {
  const {
    formulaire,
    categoriesCreation,
    platsCompatibles,
    changerChampCreation,
    basculerPlatCompatible,
    basculerDisponible,
    enregistrerAccompagnement,
    annulerCreation,
  } = accompagnements;

  return (
    <aside className="accomp-panneau">
      <div className="accomp-panneau__carte">
        <div className="accomp-panneau__tete">
          <div>
            <span className="accomp-panneau__eyebrow">
              <span className="material-symbols-outlined" aria-hidden="true">
                restaurant
              </span>
              Fiche technique
            </span>
            <h2 className="accomp-panneau__titre">
              Création rapide d&apos;accompagnement
            </h2>
          </div>
          <span className="accomp-panneau__tag">Nouveau</span>
        </div>

        <form
          className="accomp-form"
          onSubmit={(evenement) => {
            evenement.preventDefault();
            enregistrerAccompagnement();
          }}
        >
          <label className="accomp-champ" htmlFor="acc-nom">
            <span className="accomp-champ__label">
              Nom de l&apos;accompagnement ou sauce *
            </span>
            <input
              id="acc-nom"
              name="nom"
              className="accomp-champ__saisie"
              type="text"
              value={formulaire.nom}
              onChange={(evenement) =>
                changerChampCreation('nom', evenement.target.value)
              }
              placeholder="ex : Miondo vapeur de Manoka..."
            />
            <span className="accomp-champ__aide">
              Ce titre apparaîtra sur les tickets d&apos;envoi cuisine KDS.
            </span>
          </label>

          <label className="accomp-champ" htmlFor="acc-cat">
            <span className="accomp-champ__label">Catégorie de garniture *</span>
            <select
              id="acc-cat"
              name="categorie"
              className="accomp-champ__saisie"
              value={formulaire.categorie}
              onChange={(evenement) =>
                changerChampCreation('categorie', evenement.target.value)
              }
            >
              {categoriesCreation.map((categorie) => (
                <option key={categorie.id} value={categorie.id}>
                  {categorie.libelle}
                </option>
              ))}
            </select>
          </label>

          <div className="accomp-tarif">
            <span className="accomp-champ__label">Modèle de tarification</span>
            <div className="accomp-tarif__choix">
              <label
                className={`accomp-tarif__option${
                  formulaire.mode === 'inclus' ? ' is-actif' : ''
                }`}
              >
                <input
                  type="radio"
                  name="mode"
                  value="inclus"
                  checked={formulaire.mode === 'inclus'}
                  onChange={() => changerChampCreation('mode', 'inclus')}
                />
                Inclus (0 FCFA)
              </label>
              <label
                className={`accomp-tarif__option${
                  formulaire.mode === 'payant' ? ' is-actif' : ''
                }`}
              >
                <input
                  type="radio"
                  name="mode"
                  value="payant"
                  checked={formulaire.mode === 'payant'}
                  onChange={() => changerChampCreation('mode', 'payant')}
                />
                Extra payant
              </label>
            </div>

            {formulaire.mode === 'payant' ? (
              <label className="accomp-montant" htmlFor="acc-montant">
                <span className="accomp-champ__aide">
                  Montant du supplément :
                </span>
                <span className="accomp-montant__champ">
                  <input
                    id="acc-montant"
                    name="montant"
                    type="number"
                    min="0"
                    value={formulaire.montant}
                    onChange={(evenement) =>
                      changerChampCreation('montant', evenement.target.value)
                    }
                    placeholder="1000"
                  />
                  <span className="accomp-montant__devise">FCFA</span>
                </span>
              </label>
            ) : null}
          </div>

          <div className="accomp-champ">
            <span className="accomp-champ__label">
              Plats compatibles proposés au client
            </span>
            <div className="accomp-puces">
              {platsCompatibles.map((plat) => {
                const actif = formulaire.plats.includes(plat);
                return (
                  <button
                    key={plat}
                    type="button"
                    className={`accomp-puce${actif ? ' is-actif' : ''}`}
                    onClick={() => basculerPlatCompatible(plat)}
                    aria-pressed={actif}
                  >
                    {plat}
                  </button>
                );
              })}
            </div>
          </div>

          <div className="accomp-dispo">
            <div>
              <span className="accomp-champ__label">Disponible immédiatement</span>
              <span className="accomp-champ__aide">
                Visible sur tablettes serveurs &amp; QR Code
              </span>
            </div>
            <button
              type="button"
              className={`accomp-switch${
                formulaire.disponible ? ' is-actif' : ''
              }`}
              onClick={basculerDisponible}
              aria-pressed={formulaire.disponible}
              aria-label="Basculer la disponibilité immédiate"
            >
              <span className="accomp-switch__curseur" aria-hidden="true" />
            </button>
          </div>

          <div className="accomp-form__actions">
            <button type="submit" className="accomp-btn accomp-btn--enregistrer">
              <span className="material-symbols-outlined" aria-hidden="true">
                save
              </span>
              Enregistrer l&apos;accompagnement
            </button>
            <button
              type="button"
              className="accomp-btn accomp-btn--annuler"
              onClick={annulerCreation}
            >
              Annuler
            </button>
          </div>
        </form>

        <p className="accomp-panneau__note">
          <span className="material-symbols-outlined" aria-hidden="true">
            local_fire_department
          </span>
          Chaque supplément sélectionné en caisse génère un ordre distinct sur
          les écrans de préparation braises ou cuissons vapeur.
        </p>
      </div>
    </aside>
  );
}

/**
 * Espace Direction — Gestion des Accompagnements & Suppléments.
 * Vue pure : le catalogue, les filtres et le formulaire viennent du contrôleur.
 */
export default function AccompagnementsView({
  session,
  accompagnements,
  onOuvrirPersonnel,
  ongletActif,
  onChangerOnglet,
}) {
  const {
    itemsFiltres,
    metriques,
    recherche,
    filtreCategorie,
    filtrePrix,
    filtreStock,
    categories,
    filtresPrix,
    filtresStock,
    changerRecherche,
    changerFiltreCategorie,
    changerFiltrePrix,
    changerFiltreStock,
    basculerRupture,
    modifierAccompagnement,
    exporterCarte,
  } = accompagnements;

  return (
    <div className="direction-app">
      <EnTeteDirection
        session={session}
        onOuvrirPersonnel={onOuvrirPersonnel}
        ongletActif={ongletActif}
        onChangerOnglet={onChangerOnglet}
      />

      <main className="accomp-main">
        <section className="accomp-entete">
          <div className="accomp-entete__bloc">
            <span className="eyebrow eyebrow--gold">
              02 / Catalogue culinaire
            </span>
            <h1 className="accomp-entete__titre">
              Gestion des Accompagnements &amp; Suppléments
            </h1>
            <p className="accomp-entete__texte">
              Maîtrise des compositions du terroir camerounais, gestion fine des
              déclinaisons gratuites et tarification des extras gourmets pour
              les salles de Douala.
            </p>
          </div>

          <div className="accomp-entete__actions">
            <button
              type="button"
              className="accomp-btn accomp-btn--export"
              onClick={exporterCarte}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                file_download
              </span>
              Export carte (.PDF)
            </button>
            <button
              type="button"
              className="accomp-btn accomp-btn--creer"
              onClick={() =>
                document.getElementById('acc-nom')?.focus()
              }
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                add_circle
              </span>
              + Nouvel accompagnement / supplément
            </button>
          </div>
        </section>

        <section className="accomp-kpis">
          <CarteKpi
            libelle="Total accompagnements"
            icone="inventory_2"
            ton="gold"
            valeur={String(metriques.total).padStart(2, '0')}
            suffixe="Références"
            piedGauche="Cartes Douala & VIP"
            piedDroit="100% actifs"
          />
          <CarteKpi
            libelle="Inclus par défaut (0 FCFA)"
            icone="check_circle"
            ton="sage"
            valeur={String(metriques.inclus).padStart(2, '0')}
            suffixe="Garnitures du Terroir"
            piedGauche="Miondo, Bobolo, Vapeurs"
            piedDroit="Service inclus"
          />
          <CarteKpi
            libelle="Suppléments payants"
            icone="monetization_on"
            ton="gold"
            valeur={String(metriques.payants).padStart(2, '0')}
            suffixe="Extras rémunérés"
            piedGauche="Fritures & Sauces rares"
            piedDroit="+800 à +1 500 F"
          />
          <CarteKpi
            libelle="Statut des stocks"
            icone="warning"
            ton="crimson"
            valeur={String(metriques.epuises).padStart(2, '0')}
            suffixe="Épuisés temporairement"
            piedGauche="Alerte cuisine"
            piedDroit="À réactiver"
          />
        </section>

        <section className="accomp-filtres">
          <div className="accomp-filtres__ligne">
            <div className="accomp-recherche">
              <span
                className="material-symbols-outlined accomp-recherche__icone"
                aria-hidden="true"
              >
                search
              </span>
              <input
                id="accomp-recherche"
                name="recherche"
                className="accomp-recherche__champ"
                type="search"
                value={recherche}
                onChange={(evenement) => changerRecherche(evenement.target.value)}
                placeholder="Rechercher un accompagnement, une sauce, un supplément..."
                aria-label="Rechercher un accompagnement"
              />
            </div>

            <div className="accomp-segments">
              {filtresPrix.map((filtre) => {
                const actif = filtre.id === filtrePrix;
                return (
                  <button
                    key={filtre.id}
                    type="button"
                    className={`accomp-segment${actif ? ' is-actif' : ''}`}
                    onClick={() => changerFiltrePrix(filtre.id)}
                    aria-pressed={actif}
                  >
                    {filtre.libelle}
                  </button>
                );
              })}
            </div>

            <div className="accomp-segments">
              {filtresStock.map((filtre) => {
                const actif = filtre.id === filtreStock;
                return (
                  <button
                    key={filtre.id}
                    type="button"
                    className={`accomp-segment${
                      actif ? ' is-actif' : ''
                    }${filtre.id === 'rupture' ? ' accomp-segment--rupture' : ''}`}
                    onClick={() => changerFiltreStock(filtre.id)}
                    aria-pressed={actif}
                  >
                    {filtre.libelle}
                    {filtre.id === 'rupture' && metriques.epuises > 0
                      ? ` (${metriques.epuises})`
                      : ''}
                  </button>
                );
              })}
            </div>
          </div>

          <div className="accomp-categories">
            {categories.map((categorie) => {
              const actif = categorie.id === filtreCategorie;
              return (
                <button
                  key={categorie.id}
                  type="button"
                  className={`accomp-categorie${actif ? ' is-actif' : ''}`}
                  onClick={() => changerFiltreCategorie(categorie.id)}
                  aria-pressed={actif}
                >
                  {categorie.libelle}
                </button>
              );
            })}
          </div>
        </section>

        <div className="accomp-grille">
          <section className="accomp-liste">
            {itemsFiltres.length === 0 ? (
              <div className="accomp-vide">
                <span className="material-symbols-outlined" aria-hidden="true">
                  search_off
                </span>
                <p className="accomp-vide__titre">
                  Aucun accompagnement ne correspond
                </p>
                <p className="accomp-vide__texte">
                  Essayez de modifier vos filtres de catégorie, de tarif ou de
                  disponibilité.
                </p>
              </div>
            ) : (
              itemsFiltres.map((item) => (
                <CarteAccompagnement
                  key={item.id}
                  item={item}
                  onModifier={modifierAccompagnement}
                  onBasculerRupture={basculerRupture}
                />
              ))
            )}
          </section>

          <PanneauCreation accompagnements={accompagnements} />
        </div>
      </main>

      <footer className="direction-pied">
        <span>
          © Les Délices du Pays — Système Intégré de Restauration Artisanale,
          Douala
        </span>
        <span>Base de données locale · v2.4.1</span>
      </footer>
    </div>
  );
}

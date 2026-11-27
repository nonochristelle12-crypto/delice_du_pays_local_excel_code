import '../../styles/screens/menu.css';
import { formatPrix } from '../../models/platModel';

function EtapesQuantite({ plat, quantite, onAjouter, onRetirer }) {
  return (
    <div
      className="dish-stepper"
      role="group"
      aria-label={`Quantité pour ${plat.nom}`}
    >
      <button
        type="button"
        className="dish-stepper__btn"
        onClick={() => onRetirer(plat.id)}
        disabled={quantite === 0}
        aria-label={`Retirer une portion de ${plat.nom}`}
      >
        <span className="material-symbols-outlined" aria-hidden="true">
          remove
        </span>
      </button>

      <span className="dish-stepper__qty" aria-live="polite">
        {quantite}
      </span>

      <button
        type="button"
        className="dish-stepper__btn dish-stepper__btn--plus"
        onClick={() => onAjouter(plat.id)}
        aria-label={`Ajouter une portion de ${plat.nom} et choisir les accompagnements`}
      >
        <span className="material-symbols-outlined" aria-hidden="true">
          add
        </span>
      </button>
    </div>
  );
}

function PlatMenu({
  plat,
  quantite,
  mode,
  onAjouter,
  onRetirer,
  onOuvrir,
}) {
  const badge = plat.badgeMenu ?? plat.badge;
  const badgeVariante = plat.badgeMenuVariante ?? plat.badgeVariante;

  return (
    <article className={`menu-dish menu-dish--${mode}`}>
      <button
        type="button"
        className="menu-dish__open"
        onClick={() => onOuvrir(plat.id)}
        aria-label={`Voir la fiche de ${plat.nom}`}
      />

      <div className="menu-dish__media">
        <img src={plat.image} alt={plat.nom} loading="lazy" />
        <span className={`menu-dish__badge menu-dish__badge--${badgeVariante}`}>
          {badge}
        </span>
      </div>

      <div className="menu-dish__body">
        <h4 className="menu-dish__title">{plat.nom}</h4>
        <p className="menu-dish__desc">{plat.description}</p>

        <div className="menu-dish__footer">
          <span className="menu-dish__price">
            {formatPrix(plat.prix)} <span>FCFA</span>
          </span>

          <EtapesQuantite
            plat={plat}
            quantite={quantite}
            onAjouter={onAjouter}
            onRetirer={onRetirer}
          />
        </div>
      </div>
    </article>
  );
}

/**
 * Écran 3 — Menu. Vue pure : le filtrage et les quantités viennent du contrôleur.
 */
export default function MenuView({
  groupes,
  groupeActif,
  categorieActive,
  affichage,
  plats,
  quantites,
  nbArticles,
  total,
  onChangerGroupe,
  onChangerCategorie,
  onChangerAffichage,
  onAjouter,
  onRetirer,
  onOuvrirPlat,
  onCommander,
}) {
  const groupe = groupes.find((item) => item.id === groupeActif) ?? groupes[0];
  const mode = affichage;
  const titreSection =
    groupeActif === 'boissons' ? 'Boissons & Nectars' : "Plats d'Exception";

  return (
    <div className="screen menu-screen">
      <header className="menu-hero">
        <span className="eyebrow eyebrow--gold">
          L&apos;Art Culinaire Camerounais
        </span>
        <h2 className="menu-hero__title">Menu Dégustation</h2>
        <p className="menu-hero__text">
          Sélection raffinée de mets emblématiques préparés avec noblesse,
          épices rares et herbes fraîches du terroir.
        </p>
      </header>

      <div className="menu-tabs" role="tablist" aria-label="Groupes de la carte">
        {groupes.map((item) => {
          const actif = item.id === groupeActif;

          return (
            <button
              key={item.id}
              type="button"
              role="tab"
              aria-selected={actif}
              className={`menu-tab${actif ? ' menu-tab--active' : ''}`}
              onClick={() => onChangerGroupe(item.id)}
            >
              {item.libelle}
            </button>
          );
        })}
      </div>

      <div className="menu-chips" role="group" aria-label="Filtres de la carte">
        {groupe.categories.map((categorie) => {
          const actif = categorie.id === categorieActive;

          return (
            <button
              key={categorie.id}
              type="button"
              aria-pressed={actif}
              className={`menu-chip${actif ? ' menu-chip--active' : ''}`}
              onClick={() => onChangerCategorie(categorie.id)}
            >
              {categorie.libelle}
            </button>
          );
        })}
      </div>

      <section className="menu-section" aria-labelledby="titre-section-menu">
        <header className="menu-section__head">
          <div className="menu-section__titles">
            <h3 className="menu-section__title" id="titre-section-menu">
              {titreSection}
            </h3>
            <span className="menu-section__count">
              ({plats.length} création{plats.length > 1 ? 's' : ''})
            </span>
          </div>

          <div
            className="menu-density"
            role="group"
            aria-label="Densité d'affichage"
          >
            <button
              type="button"
              aria-pressed={mode === 'grille'}
              className={`menu-density__btn${mode === 'grille' ? ' menu-density__btn--active' : ''}`}
              onClick={() => onChangerAffichage('grille')}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                grid_view
              </span>
              <span>Grille</span>
            </button>

            <button
              type="button"
              aria-pressed={mode === 'grandes'}
              className={`menu-density__btn${mode === 'grandes' ? ' menu-density__btn--active' : ''}`}
              onClick={() => onChangerAffichage('grandes')}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                view_agenda
              </span>
              <span>Grandes</span>
            </button>

            <button
              type="button"
              aria-pressed={mode === 'compact'}
              className={`menu-density__btn${mode === 'compact' ? ' menu-density__btn--active' : ''}`}
              onClick={() => onChangerAffichage('compact')}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                view_list
              </span>
              <span>Compact</span>
            </button>
          </div>
        </header>

        <div
          className={`menu-list${mode === 'grille' ? ' menu-list--grille' : ''}`}
        >
          {plats.length === 0 ? (
            <p className="menu-empty">
              Aucune création dans cette catégorie pour le moment.
            </p>
          ) : (
            plats.map((plat) => (
              <PlatMenu
                key={plat.id}
                plat={plat}
                quantite={quantites[plat.id] ?? 0}
                mode={mode}
                onAjouter={onAjouter}
                onRetirer={onRetirer}
                onOuvrir={onOuvrirPlat}
              />
            ))
          )}
        </div>
      </section>

      {nbArticles > 0 ? (
        <div className="menu-cart-bar">
          <div className="menu-cart-bar__infos">
            <span className="menu-cart-bar__icon" aria-hidden="true">
              <span className="material-symbols-outlined">shopping_bag</span>
              <span className="menu-cart-bar__badge">{nbArticles}</span>
            </span>

            <span className="menu-cart-bar__text">
              <span className="menu-cart-bar__label">Panier</span>
              <span className="menu-cart-bar__total">
                {formatPrix(total)} FCFA
              </span>
            </span>
          </div>

          <button
            type="button"
            className="menu-cart-bar__cta"
            onClick={onCommander}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              shopping_cart_checkout
            </span>
            <span>Commander</span>
          </button>
        </div>
      ) : null}
    </div>
  );
}

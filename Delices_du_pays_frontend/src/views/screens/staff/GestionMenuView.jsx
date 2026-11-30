import EnTeteDirection from '../../components/EnTeteDirection';
import '../../../styles/screens/gestion-menu.css';
import { formatPrix } from '../../../models/platModel';

function CarteKpi({ libelle, valeur, ton, pastille, chip }) {
  return (
    <div className="gestion-kpi">
      <div className="gestion-kpi__tete">
        <span className="gestion-kpi__libelle">{libelle}</span>
        {pastille ? (
          <span className={`gestion-kpi__pastille gestion-kpi__pastille--${ton}`} />
        ) : (
          <span className="material-symbols-outlined" aria-hidden="true">
            restaurant_menu
          </span>
        )}
      </div>
      <div className="gestion-kpi__pied">
        <span className="gestion-kpi__valeur">{valeur}</span>
        {chip ? (
          <span className={`gestion-kpi__chip gestion-kpi__chip--${ton}`}>
            {chip}
          </span>
        ) : null}
      </div>
    </div>
  );
}

function CartePlat({ plat, onChangerStatut, onModifier }) {
  return (
    <article className={`gestion-plat${plat.epuise ? ' is-epuise' : ''}`}>
      <div className="gestion-plat__principal">
        <img
          className="gestion-plat__image"
          src={plat.image}
          alt={plat.nom}
          loading="lazy"
        />

        <div className="gestion-plat__infos">
          <div className="gestion-plat__meta">
            <span className="gestion-plat__categorie">
              {plat.categorieLibelle}
            </span>
            <span className="gestion-plat__sep" aria-hidden="true">
              •
            </span>
            <span className="gestion-plat__temps">
              <span className="material-symbols-outlined" aria-hidden="true">
                schedule
              </span>
              {plat.temps}
            </span>
          </div>

          <h2 className="gestion-plat__nom">{plat.nom}</h2>
          <p className="gestion-plat__accompagnements">
            Accompagnements : {plat.accompagnements}
          </p>
        </div>
      </div>

      <div className="gestion-plat__droite">
        <div className="gestion-plat__prix-bloc">
          <span className="gestion-plat__prix">
            {formatPrix(plat.prix)} <span>FCFA</span>
          </span>
          <span
            className={`gestion-plat__statut gestion-plat__statut--${plat.statutTon}`}
          >
            <span className="gestion-plat__pastille" aria-hidden="true" />
            {plat.statutLibelle}
          </span>
        </div>

        <div className="gestion-plat__actions">
          <button
            type="button"
            className="gestion-btn gestion-btn--modifier"
            onClick={() => onModifier(plat.id)}
          >
            Modifier
          </button>
          <button
            type="button"
            className={`gestion-btn gestion-btn--${plat.action.ton}`}
            onClick={() => onChangerStatut(plat.id)}
          >
            {plat.action.libelle}
          </button>
        </div>
      </div>
    </article>
  );
}

/**
 * Espace Direction — Gestion du Menu & Disponibilités.
 * Vue pure : le catalogue, les filtres et les actions viennent du contrôleur.
 */
export default function GestionMenuView({
  session,
  menu,
  onOuvrirPersonnel,
  onCreerPlat,
  ongletActif,
  onChangerOnglet,
}) {
  const {
    platsFiltres,
    metriques,
    recherche,
    filtreStatut,
    filtreCategorie,
    filtresStatut,
    categoriesMenu,
    changerRecherche,
    changerFiltreStatut,
    changerFiltreCategorie,
    changerStatutPlat,
    modifierPlat,
  } = menu;

  return (
    <div className="gestion-app">
      <EnTeteDirection
        session={session}
        onOuvrirPersonnel={onOuvrirPersonnel}
        ongletActif={ongletActif}
        onChangerOnglet={onChangerOnglet}
      />

      <main className="gestion-main">
        <section className="gestion-entete">
          <div className="gestion-entete__bloc">
            <span className="eyebrow eyebrow--gold">
              01 / Catalogue culinaire
            </span>
            <h1 className="gestion-entete__titre">
              Gestion du Menu &amp; Disponibilités
            </h1>
          </div>

          <button type="button" className="gestion-creer" onClick={onCreerPlat}>
            <span className="material-symbols-outlined" aria-hidden="true">
              add
            </span>
            Créer un nouveau plat
          </button>
        </section>

        <section className="gestion-kpis">
          <CarteKpi
            libelle="Total des plats"
            valeur={`${metriques.total} Plats`}
            ton="gold"
          />
          <CarteKpi
            libelle="Plats actifs"
            valeur={`${metriques.actifs} Actifs`}
            ton="sage"
            pastille
            chip={`${metriques.pourcentageActifs}% CARTE`}
          />
          <CarteKpi
            libelle="En attente gérant"
            valeur={`${metriques.enAttente} Proposition${metriques.enAttente > 1 ? 's' : ''}`}
            ton="amber"
            pastille
            chip="À VALIDER"
          />
          <CarteKpi
            libelle="Ruptures"
            valeur={`${metriques.epuises} Épuisé${metriques.epuises > 1 ? 's' : ''}`}
            ton="crimson"
            pastille
            chip="À RÉACTIVER"
          />
        </section>

        <section className="gestion-filtres">
          <div className="gestion-filtres__ligne">
            <div className="gestion-recherche">
              <span
                className="material-symbols-outlined gestion-recherche__icone"
                aria-hidden="true"
              >
                search
              </span>
              <input
                id="gestion-recherche"
                name="recherche"
                className="gestion-recherche__champ"
                type="search"
                value={recherche}
                onChange={(event) => changerRecherche(event.target.value)}
                placeholder="Rechercher un plat, un ingrédient ou un accompagnement..."
                aria-label="Rechercher un plat"
              />
            </div>

            <div className="gestion-statuts">
              <span className="gestion-statuts__legende">Statut :</span>
              {filtresStatut.map((filtre) => {
                const actif = filtre.id === filtreStatut;
                return (
                  <button
                    key={filtre.id}
                    type="button"
                    className={`gestion-statut${actif ? ' is-actif' : ''}`}
                    onClick={() => changerFiltreStatut(filtre.id)}
                    aria-pressed={actif}
                  >
                    {filtre.libelle}
                  </button>
                );
              })}
            </div>
          </div>

          <div className="gestion-categories">
            {categoriesMenu.map((categorie) => {
              const actif = categorie.id === filtreCategorie;
              return (
                <button
                  key={categorie.id}
                  type="button"
                  className={`gestion-categorie${actif ? ' is-actif' : ''}`}
                  onClick={() => changerFiltreCategorie(categorie.id)}
                  aria-pressed={actif}
                >
                  {categorie.libelle}
                </button>
              );
            })}
          </div>
        </section>

        <section className="gestion-liste">
          {platsFiltres.length === 0 ? (
            <div className="gestion-vide">
              <span className="material-symbols-outlined" aria-hidden="true">
                search_off
              </span>
              <p className="gestion-vide__titre">
                Aucun plat ne correspond à votre recherche
              </p>
              <p className="gestion-vide__texte">
                Essayez de modifier vos filtres de catégorie ou de statut.
              </p>
            </div>
          ) : (
            platsFiltres.map((plat) => (
              <CartePlat
                key={plat.id}
                plat={plat}
                onChangerStatut={changerStatutPlat}
                onModifier={modifierPlat}
              />
            ))
          )}
        </section>
      </main>

      <footer className="gestion-pied">
        <span>Les Délices du Pays · Douala</span>
        <span>Système de Gestion Culinaire &amp; KDS</span>
      </footer>
    </div>
  );
}

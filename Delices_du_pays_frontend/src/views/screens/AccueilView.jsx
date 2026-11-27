import '../../styles/screens/accueil.css';
import { formatPrix } from '../../models/platModel';

function BoutonAjouter({ plat, onAjouter, compact = false }) {
  return (
    <button
      type="button"
      className={`dish-add${compact ? ' dish-add--small' : ''}`}
      onClick={() => onAjouter(plat.id)}
      aria-label={`Ajouter ${plat.nom} et choisir les accompagnements`}
    >
      <span className="material-symbols-outlined" aria-hidden="true">
        add
      </span>
      <span>Ajouter</span>
    </button>
  );
}

function CartePlat({ plat, onAjouter, onOuvrir }) {
  return (
    <article className="dish-card">
      <button
        type="button"
        className="dish-card__open"
        onClick={() => onOuvrir(plat.id)}
        aria-label={`Voir la fiche de ${plat.nom}`}
      />

      <div className="dish-card__media">
        <img src={plat.image} alt={plat.nom} loading="lazy" />
        <span className={`dish-badge dish-badge--${plat.badgeVariante}`}>
          {plat.badge}
        </span>
        <span className="dish-price">
          {formatPrix(plat.prix)} <span>FCFA</span>
        </span>
      </div>

      <div className="dish-card__body">
        <h4 className="dish-card__title">{plat.nom}</h4>
        <p className="dish-card__desc">{plat.description}</p>

        <div className="dish-card__footer">
          <span className="dish-card__meta">
            <span className="material-symbols-outlined" aria-hidden="true">
              schedule
            </span>
            <span>{plat.temps}</span>
            <span className="dish-card__dot" aria-hidden="true">
              •
            </span>
            <span
              className={`dish-card__note dish-card__note--${plat.noteVariante}`}
            >
              {plat.note}
            </span>
          </span>

          <BoutonAjouter plat={plat} onAjouter={onAjouter} />
        </div>
      </div>
    </article>
  );
}

function CartePlatCompacte({ plat, onAjouter, onOuvrir }) {
  return (
    <article className="dish-compact">
      <button
        type="button"
        className="dish-card__open"
        onClick={() => onOuvrir(plat.id)}
        aria-label={`Voir la fiche de ${plat.nom}`}
      />

      <div className="dish-compact__media">
        <img src={plat.image} alt={plat.nom} loading="lazy" />
      </div>

      <div className="dish-compact__body">
        <div className="dish-compact__head">
          <span className="eyebrow eyebrow--gold">{plat.surTitre}</span>
          <span className="dish-compact__price">
            {formatPrix(plat.prix)} <span>FCFA</span>
          </span>
        </div>

        <h4 className="dish-compact__title">{plat.nom}</h4>
        <p className="dish-compact__desc">{plat.description}</p>

        <div className="dish-compact__footer">
          <BoutonAjouter plat={plat} onAjouter={onAjouter} compact />
        </div>
      </div>
    </article>
  );
}

/**
 * Écran 2 — Accueil. Vue pure : table, plats et actions viennent du contrôleur.
 */
export default function AccueilView({
  table,
  plats,
  onChangerTable,
  onOuvrirMenu,
  onAppelerServeur,
  onOuvrirPlat,
  onAjouter,
}) {
  const platsPrincipaux = plats.slice(0, 2);
  const platsSecondaires = plats.slice(2);

  return (
    <div className="screen home-screen">
      <section className="welcome-card" aria-labelledby="titre-accueil">
        <span className="welcome-card__glow" aria-hidden="true" />

        <div className="welcome-card__head">
          <span className="eyebrow eyebrow--gold">Gastronomie &amp; Terroir</span>
          <button
            type="button"
            className="welcome-card__table"
            onClick={onChangerTable}
            aria-label={`Changer de table, actuellement table ${table.numero}`}
          >
            <span>Table {table.numero}</span>
            <span className="material-symbols-outlined" aria-hidden="true">
              edit
            </span>
          </button>
        </div>

        <h2 className="welcome-card__title" id="titre-accueil">
          Bienvenue aux Délices du Pays
        </h2>
        <p className="welcome-card__text">
          Saveurs authentiques du Wouri aux savanes du Cameroun, orchestrées
          avec délicatesse par notre brigade d&apos;excellence.
        </p>
      </section>

      <div className="home-actions">
        <button type="button" className="home-cta" onClick={onOuvrirMenu}>
          <span className="home-cta__icon">
            <span className="material-symbols-outlined" aria-hidden="true">
              restaurant_menu
            </span>
          </span>
          <span className="home-cta__label">
            Découvrir le Menu &amp; Commander
          </span>
          <span
            className="material-symbols-outlined home-cta__arrow"
            aria-hidden="true"
          >
            arrow_forward
          </span>
        </button>

        <button
          type="button"
          className="assistance-card"
          onClick={onAppelerServeur}
        >
          <span className="assistance-card__icon">
            <span className="material-symbols-outlined" aria-hidden="true">
              notifications_active
            </span>
          </span>
          <span className="assistance-card__text">
            <span className="assistance-card__title">
              Besoin d&apos;assistance ?
            </span>
            <span className="assistance-card__status">
              <span className="status-dot" aria-hidden="true" />
              Serveur {table.serveur} à proximité
            </span>
          </span>
          <span className="assistance-card__action">Appeler</span>
        </button>
      </div>

      <section className="home-section" aria-labelledby="titre-incontournables">
        <header className="home-section__head">
          <div>
            <span className="eyebrow eyebrow--gold">Sélection Signature</span>
            <h3 className="home-section__title" id="titre-incontournables">
              Les Incontournables
            </h3>
          </div>
          <span className="home-section__count">
            {plats.length} spécialité{plats.length > 1 ? 's' : ''}
          </span>
        </header>

        <div className="home-dishes">
          {platsPrincipaux.map((plat) => (
            <CartePlat
              key={plat.id}
              plat={plat}
              onAjouter={onAjouter}
              onOuvrir={onOuvrirPlat}
            />
          ))}

          {platsSecondaires.map((plat) => (
            <CartePlatCompacte
              key={plat.id}
              plat={plat}
              onAjouter={onAjouter}
              onOuvrir={onOuvrirPlat}
            />
          ))}
        </div>
      </section>
    </div>
  );
}

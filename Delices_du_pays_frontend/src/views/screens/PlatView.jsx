import '../../styles/screens/plat.css';
import { formatPrix } from '../../models/platModel';

/**
 * Écran 4 — Fiche plat. Vue pure : la sélection, la quantité et les
 * préférences sont pilotées par le contrôleur.
 */
export default function PlatView({
  plat,
  quantite,
  accompagnement,
  piment,
  optionsSelectionnees = [],
  noteChef,
  estFavori,
  accompagnements,
  niveauxPiment,
  libelleRetour = 'Menu',
  onRetour,
  onPartager,
  onBasculerFavori,
  onChangerAccompagnement,
  onChangerPiment,
  onBasculerOption,
  onChangerNote,
  onIncrementer,
  onDecrementer,
  onAjouter,
}) {
  if (!plat) return null;

  const estBoisson = plat.type === 'boisson';
  const options = plat.options ?? [];
  const supplement = options
    .filter((option) => optionsSelectionnees.includes(option.id))
    .reduce((total, option) => total + (Number(option.extraPrix) || 0), 0);
  const total = (plat.prix + supplement) * quantite;

  return (
    <div className="screen plat-screen">
      <div className="plat-topbar">
        <button type="button" className="plat-back" onClick={onRetour}>
          <span className="material-symbols-outlined" aria-hidden="true">
            arrow_back_ios_new
          </span>
          <span>{libelleRetour}</span>
        </button>

        <div className="plat-topbar__actions">
          <button
            type="button"
            className="plat-icon-btn"
            onClick={onPartager}
            aria-label={`Partager ${plat.nom}`}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              share
            </span>
          </button>

          <button
            type="button"
            className={`plat-icon-btn plat-icon-btn--fav${estFavori ? ' is-active' : ''}`}
            onClick={onBasculerFavori}
            aria-pressed={estFavori}
            aria-label={
              estFavori
                ? `Retirer ${plat.nom} des favoris`
                : `Ajouter ${plat.nom} aux favoris`
            }
          >
            <span
              className={`material-symbols-outlined${estFavori ? ' icon-filled' : ''}`}
              aria-hidden="true"
            >
              favorite
            </span>
          </button>
        </div>
      </div>

      <figure className="plat-hero">
        <img src={plat.image} alt={plat.nom} />
        <span className="plat-hero__badge">
          <span className="material-symbols-outlined" aria-hidden="true">
            verified
          </span>
          {plat.badge}
        </span>
        <figcaption className="plat-hero__time">
          <span className="material-symbols-outlined" aria-hidden="true">
            schedule
          </span>
          {plat.temps} de préparation
        </figcaption>
      </figure>

      <section className="plat-card plat-intro" aria-labelledby="titre-plat">
        <div className="plat-intro__head">
          <div>
            <span className="plat-origin">
              <span className="material-symbols-outlined" aria-hidden="true">
                location_on
              </span>
              {plat.region}
            </span>
            <h2 className="plat-title" id="titre-plat">
              {plat.nom}
            </h2>
          </div>

          <span className="plat-price">
            {formatPrix(plat.prix)}
            <span>FCFA</span>
          </span>
        </div>
      </section>

      {!estBoisson ? (
        <>
          <section className="plat-card" aria-labelledby="titre-accompagnement">
            <header className="plat-card__head">
              <div>
                <h3 className="plat-card__title" id="titre-accompagnement">
                  Choix de l&apos;accompagnement
                </h3>
                <p className="plat-card__hint">
                  Sélectionnez 1 garniture incluse
                </p>
              </div>
              <span className="plat-card__badge">Requis</span>
            </header>

            <div
              className="plat-sides"
              role="radiogroup"
              aria-labelledby="titre-accompagnement"
            >
              {accompagnements.map((option) => {
                const selectionne = option.id === accompagnement;

                return (
                  <label
                    key={option.id}
                    className={`plat-side${selectionne ? ' is-selected' : ''}`}
                  >
                    <span className="plat-side__main">
                      <input
                        type="radio"
                        name="accompagnement"
                        value={option.id}
                        checked={selectionne}
                        onChange={() => onChangerAccompagnement(option.id)}
                      />
                      <span>
                        <span className="plat-side__title">
                          {option.libelle}
                          {option.recommande ? (
                            <span className="plat-side__tag">Recommandé</span>
                          ) : null}
                        </span>
                        <span className="plat-side__desc">
                          {option.description}
                        </span>
                      </span>
                    </span>

                    <span className="plat-side__inclus">Inclus</span>
                  </label>
                );
              })}
            </div>
          </section>

          <section className="plat-card" aria-labelledby="titre-piment">
            <header className="plat-card__head">
              <div>
                <h3 className="plat-card__title" id="titre-piment">
                  Intensité du piment
                </h3>
                <p className="plat-card__hint">Adapté à votre palais</p>
              </div>
              <span
                className="material-symbols-outlined plat-card__flame"
                aria-hidden="true"
              >
                local_fire_department
              </span>
            </header>

            <div
              className="plat-chilis"
              role="radiogroup"
              aria-labelledby="titre-piment"
            >
              {niveauxPiment.map((niveau) => {
                const selectionne = niveau.id === piment;

                return (
                  <label
                    key={niveau.id}
                    className={`plat-chili${selectionne ? ' is-selected' : ''}`}
                  >
                    <input
                      type="radio"
                      name="piment"
                      value={niveau.id}
                      checked={selectionne}
                      onChange={() => onChangerPiment(niveau.id)}
                    />
                    <span
                      className={`material-symbols-outlined plat-chili__icon plat-chili__icon--${niveau.id}`}
                      aria-hidden="true"
                    >
                      {niveau.icone}
                    </span>
                    <span className="plat-chili__title">{niveau.libelle}</span>
                    <span className="plat-chili__desc">
                      {niveau.description}
                    </span>
                  </label>
                );
              })}
            </div>
          </section>
        </>
      ) : null}

      {options.length ? (
        <section className="plat-card" aria-labelledby="titre-options">
          <header className="plat-card__head">
            <div>
              <h3 className="plat-card__title" id="titre-options">
                Options supplémentaires
              </h3>
              <p className="plat-card__hint">
                Personnalisez votre plat, suppléments affichés
              </p>
            </div>
            <span className="plat-card__badge">Facultatif</span>
          </header>

          <div className="plat-options">
            {options.map((option) => {
              const selectionne = optionsSelectionnees.includes(option.id);

              return (
                <label
                  key={option.id}
                  className={`plat-option${selectionne ? ' is-selected' : ''}`}
                >
                  <input
                    type="checkbox"
                    checked={selectionne}
                    onChange={() => onBasculerOption(option.id)}
                  />
                  <span className="plat-option__mark" aria-hidden="true" />
                  <span className="plat-option__title">{option.nom}</span>
                  <span className="plat-option__price">
                    {option.extraPrix > 0
                      ? `+${formatPrix(option.extraPrix)} FCFA`
                      : 'Inclus'}
                  </span>
                </label>
              );
            })}
          </div>
        </section>
      ) : null}

      <section className="plat-card" aria-labelledby="titre-histoire">
        <header className="plat-card__head">
          <h3 className="plat-card__title" id="titre-histoire">
            <span className="material-symbols-outlined" aria-hidden="true">
              auto_stories
            </span>
            L&apos;Histoire du Plat
          </h3>
        </header>

        <p className="plat-desc">{plat.descriptionLongue}</p>
      </section>

      <section className="plat-card" aria-labelledby="titre-composition">
        <header className="plat-card__head">
          <h3 className="plat-card__title" id="titre-composition">
            <span className="material-symbols-outlined" aria-hidden="true">
              workspace_premium
            </span>
            Composition &amp; Ingrédients Nobles
          </h3>
          <span className="plat-card__badge">100% Frais</span>
        </header>

        <ul className="plat-ingredients">
          {plat.ingredients.map((ingredient) => (
            <li className="plat-ingredient" key={ingredient}>
              {ingredient}
            </li>
          ))}
        </ul>

        <p className="plat-allergenes">
          <span className="material-symbols-outlined" aria-hidden="true">
            info
          </span>
          <span>Allergènes : {plat.allergenes}</span>
        </p>
      </section>

      <section className="plat-card" aria-labelledby="titre-note">
        <label className="plat-note__label" htmlFor="note-chef" id="titre-note">
          <span className="material-symbols-outlined" aria-hidden="true">
            edit_note
          </span>
          Instructions pour la brigade
        </label>
        <p className="plat-note__hint">
          Une préférence particulière ou restriction alimentaire ?
        </p>
        <textarea
          id="note-chef"
          className="plat-note__field"
          rows="2"
          value={noteChef}
          onChange={(evenement) => onChangerNote(evenement.target.value)}
          placeholder="Ex : Gambas bien saisies, sans sel d'assaisonnement ajouté…"
        />
      </section>

      <div className="plat-tray">
        <div className="plat-tray__inner">
          <div className="plat-qty" role="group" aria-label="Quantité choisie">
            <button
              type="button"
              className="plat-qty__btn"
              onClick={onDecrementer}
              disabled={quantite <= 1}
              aria-label="Retirer une portion"
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                remove
              </span>
            </button>

            <span className="plat-qty__value" aria-live="polite">
              {quantite}
            </span>

            <button
              type="button"
              className="plat-qty__btn plat-qty__btn--plus"
              onClick={onIncrementer}
              aria-label="Ajouter une portion"
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                add
              </span>
            </button>
          </div>

          <button type="button" className="plat-add" onClick={onAjouter}>
            <span className="plat-add__label">
              <span className="material-symbols-outlined" aria-hidden="true">
                dinner_dining
              </span>
              <span>Ajouter</span>
            </span>
            <span className="plat-add__total">{formatPrix(total)} FCFA</span>
          </button>
        </div>
      </div>
    </div>
  );
}

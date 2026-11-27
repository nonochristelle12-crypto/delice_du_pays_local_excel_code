import { useEffect, useRef } from 'react';
import { formatPrix } from '../../models/platModel';
import '../../styles/complements-prompt.css';

/**
 * Popup de personnalisation avant ajout au panier : accompagnement, piment,
 * note et quantité. Aucune logique métier : tout vient du contrôleur.
 */
export default function ComplementsPrompt({
  plat,
  quantite,
  accompagnement,
  piment,
  optionsSelectionnees = [],
  note,
  accompagnements,
  niveauxPiment,
  onChangerAccompagnement,
  onChangerPiment,
  onBasculerOption,
  onChangerNote,
  onIncrementer,
  onDecrementer,
  onAjouter,
  onFermer,
}) {
  const boutonFermer = useRef(null);
  const fermerRef = useRef(onFermer);

  useEffect(() => {
    fermerRef.current = onFermer;
  }, [onFermer]);

  useEffect(() => {
    if (!plat) return undefined;

    boutonFermer.current?.focus();

    function fermerAvecEchap(evenement) {
      if (evenement.key === 'Escape') fermerRef.current();
    }

    const overflowInitial = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    window.addEventListener('keydown', fermerAvecEchap);

    return () => {
      document.body.style.overflow = overflowInitial;
      window.removeEventListener('keydown', fermerAvecEchap);
    };
  }, [plat]);

  if (!plat) return null;

  const estBoisson = plat.type === 'boisson';
  const options = plat.options ?? [];
  const supplement = options
    .filter((option) => optionsSelectionnees.includes(option.id))
    .reduce((somme, option) => somme + (Number(option.extraPrix) || 0), 0);
  const total = (plat.prix + supplement) * quantite;

  return (
    <div className="complements-prompt">
      <button
        type="button"
        className="complements-prompt__backdrop"
        onClick={onFermer}
        aria-label="Fermer la personnalisation"
        tabIndex={-1}
      />

      <section
        className="complements-sheet"
        role="dialog"
        aria-modal="true"
        aria-labelledby="titre-complements"
      >
        <span className="complements-sheet__grabber" aria-hidden="true" />

        <button
          type="button"
          className="complements-sheet__close"
          onClick={onFermer}
          aria-label="Fermer la personnalisation"
          ref={boutonFermer}
        >
          <span className="material-symbols-outlined" aria-hidden="true">
            close
          </span>
        </button>

        <header className="complements-sheet__head">
          <img
            className="complements-sheet__thumb"
            src={plat.image}
            alt=""
            width="64"
            height="64"
          />
          <div className="complements-sheet__intro">
            <span className="eyebrow eyebrow--gold">Personnalisez</span>
            <h2 className="complements-sheet__title" id="titre-complements">
              {plat.nom}
            </h2>
            <p className="complements-sheet__meta">
              {formatPrix(plat.prix)} FCFA · {plat.temps}
            </p>
          </div>
        </header>

        {!estBoisson ? (
          <>
            <section
              className="complements-section"
              aria-labelledby="titre-complements-accompagnement"
            >
              <div className="complements-section__head">
                <h3
                  className="complements-section__title"
                  id="titre-complements-accompagnement"
                >
                  Accompagnement
                </h3>
                <span className="complements-section__badge">1 inclus</span>
              </div>

              <div
                className="complements-sides"
                role="radiogroup"
                aria-labelledby="titre-complements-accompagnement"
              >
                {accompagnements.map((option) => {
                  const selectionne = option.id === accompagnement;

                  return (
                    <label
                      key={option.id}
                      className={`complements-side${selectionne ? ' is-selected' : ''}`}
                    >
                      <input
                        type="radio"
                        name="complement-accompagnement"
                        value={option.id}
                        checked={selectionne}
                        onChange={() => onChangerAccompagnement(option.id)}
                      />
                      <span
                        className="complements-side__mark"
                        aria-hidden="true"
                      />
                      <span className="complements-side__text">
                        <span className="complements-side__title">
                          {option.libelle}
                          {option.recommande ? (
                            <span className="complements-side__tag">
                              Recommandé
                            </span>
                          ) : null}
                        </span>
                        <span className="complements-side__desc">
                          {option.description}
                        </span>
                      </span>
                    </label>
                  );
                })}
              </div>
            </section>

            <section
              className="complements-section"
              aria-labelledby="titre-complements-piment"
            >
              <div className="complements-section__head">
                <h3
                  className="complements-section__title"
                  id="titre-complements-piment"
                >
                  Intensité du piment
                </h3>
                <span
                  className="material-symbols-outlined complements-section__flame"
                  aria-hidden="true"
                >
                  local_fire_department
                </span>
              </div>

              <div
                className="complements-chilis"
                role="radiogroup"
                aria-labelledby="titre-complements-piment"
              >
                {niveauxPiment.map((niveau) => {
                  const selectionne = niveau.id === piment;

                  return (
                    <label
                      key={niveau.id}
                      className={`complements-chili${selectionne ? ' is-selected' : ''}`}
                    >
                      <input
                        type="radio"
                        name="complement-piment"
                        value={niveau.id}
                        checked={selectionne}
                        onChange={() => onChangerPiment(niveau.id)}
                      />
                      <span
                        className={`material-symbols-outlined complements-chili__icon complements-chili__icon--${niveau.id}`}
                        aria-hidden="true"
                      >
                        {niveau.icone}
                      </span>
                      <span className="complements-chili__title">
                        {niveau.libelle}
                      </span>
                      <span className="complements-chili__desc">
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
          <section
            className="complements-section"
            aria-labelledby="titre-complements-options"
          >
            <div className="complements-section__head">
              <h3
                className="complements-section__title"
                id="titre-complements-options"
              >
                Options supplémentaires
              </h3>
              <span className="complements-section__badge">Facultatif</span>
            </div>

            <div className="complements-options">
              {options.map((option) => {
                const selectionne = optionsSelectionnees.includes(option.id);

                return (
                  <label
                    key={option.id}
                    className={`complements-option${selectionne ? ' is-selected' : ''}`}
                  >
                    <input
                      type="checkbox"
                      checked={selectionne}
                      onChange={() => onBasculerOption(option.id)}
                    />
                    <span
                      className="complements-option__mark"
                      aria-hidden="true"
                    />
                    <span className="complements-option__title">
                      {option.nom}
                    </span>
                    <span className="complements-option__price">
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

        <section className="complements-section">
          <label
            className="complements-note__label"
            htmlFor="note-complement"
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              edit_note
            </span>
            Note pour la brigade
          </label>
          <textarea
            id="note-complement"
            className="complements-note__field"
            rows="2"
            value={note}
            onChange={(evenement) => onChangerNote(evenement.target.value)}
            placeholder="Ex : sans oignon, bien épicé, allergie aux arachides…"
          />
        </section>

        <footer className="complements-sheet__footer">
          <div
            className="complements-qty"
            role="group"
            aria-label="Quantité choisie"
          >
            <button
              type="button"
              className="complements-qty__btn"
              onClick={onDecrementer}
              disabled={quantite <= 1}
              aria-label="Retirer une portion"
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                remove
              </span>
            </button>

            <span className="complements-qty__value" aria-live="polite">
              {quantite}
            </span>

            <button
              type="button"
              className="complements-qty__btn complements-qty__btn--plus"
              onClick={onIncrementer}
              aria-label="Ajouter une portion"
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                add
              </span>
            </button>
          </div>

          <button
            type="button"
            className="complements-add"
            onClick={onAjouter}
          >
            <span className="complements-add__label">
              <span className="material-symbols-outlined" aria-hidden="true">
                shopping_bag
              </span>
              <span>Ajouter au panier</span>
            </span>
            <span className="complements-add__total">
              {formatPrix(total)} FCFA
            </span>
          </button>
        </footer>
      </section>
    </div>
  );
}

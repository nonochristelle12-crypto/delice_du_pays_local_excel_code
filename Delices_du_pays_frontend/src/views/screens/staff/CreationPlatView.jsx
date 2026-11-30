import EnTeteDirection from '../../components/EnTeteDirection';
import '../../../styles/screens/creation-plat.css';

/**
 * Espace Direction — Créer ou proposer un nouveau plat.
 * Vue pure : la fiche technique, l'aperçu temps réel et le suivi des plats
 * récents viennent du contrôleur.
 */
export default function CreationPlatView({
  session,
  creation,
  onOuvrirPersonnel,
  onRetour,
  ongletActif,
  onChangerOnglet,
}) {
  const {
    champs,
    photo,
    accompagnements,
    accompagnementsPersonnalises,
    accompagnementsDisponibles,
    categories,
    options,
    optionsService,
    panneauAccompagnement,
    nouvelAccompagnement,
    nouveauPrixAccompagnement,
    apercu,
    confirmation,
    erreur,
    platsRecents,
    changerChamp,
    changerPrix,
    changerPhoto,
    basculerAccompagnement,
    basculerOption,
    ouvrirPanneauAccompagnement,
    annulerPanneauAccompagnement,
    changerNouvelAccompagnement,
    changerNouveauPrix,
    ajouterAccompagnementPersonnalise,
    retirerAccompagnementPersonnalise,
    soumettre,
    enregistrerBrouillon,
    basculerRuptureRecent,
    modifierPlatRecent,
  } = creation;

  return (
    <div className="direction-app">
      <EnTeteDirection
        session={session}
        onOuvrirPersonnel={onOuvrirPersonnel}
        ongletActif={ongletActif}
        onChangerOnglet={onChangerOnglet}
      />

      <main className="creation-main">
        <div className="creation-grille">
          <section className="creation-principal">
            <div className="creation-entete">
              <button type="button" className="creation-retour" onClick={onRetour}>
                <span className="material-symbols-outlined" aria-hidden="true">
                  arrow_back
                </span>
                Gestion du menu
              </button>

              <div className="creation-entete__ligne">
                <div>
                  <span className="eyebrow eyebrow--gold">
                    01 / Fiche Technique Culinaire
                  </span>
                  <h1 className="creation-titre">
                    Créer ou proposer un nouveau plat
                  </h1>
                </div>
                <span className="creation-lieu">
                  <span className="material-symbols-outlined" aria-hidden="true">
                    restaurant_menu
                  </span>
                  Cuisine · Douala
                </span>
              </div>
            </div>

            <div className="creation-regle">
              <span
                className="material-symbols-outlined creation-regle__icone"
                aria-hidden="true"
              >
                verified_user
              </span>
              <p>
                <strong>Règle du restaurant :</strong> tout nouveau plat ou
                modification proposé par la cuisine doit être validé par le
                gérant avant d&apos;être visible sur le menu client.
              </p>
            </div>

            <form
              className="creation-form"
              onSubmit={(evenement) => {
                evenement.preventDefault();
                soumettre();
              }}
            >
              <div className="creation-form__haut">
                <div className="creation-form__colonne">
                  <label className="creation-champ" htmlFor="plat-nom">
                    <span className="creation-champ__label">Nom du plat</span>
                    <input
                      id="plat-nom"
                      name="nom"
                      className="creation-champ__saisie creation-champ__saisie--grand"
                      type="text"
                      value={champs.nom}
                      onChange={(evenement) =>
                        changerChamp('nom', evenement.target.value)
                      }
                      placeholder="Ex: Ndolé Royal Crevettes & Viande Fumée"
                    />
                  </label>

                  <div className="creation-duo">
                    <label className="creation-champ" htmlFor="plat-categorie">
                      <span className="creation-champ__label">Catégorie</span>
                      <span className="creation-select">
                        <select
                          id="plat-categorie"
                          name="categorie"
                          className="creation-select__champ"
                          value={champs.categorie}
                          onChange={(evenement) =>
                            changerChamp('categorie', evenement.target.value)
                          }
                        >
                          {categories.map((categorie) => (
                            <option key={categorie} value={categorie}>
                              {categorie}
                            </option>
                          ))}
                        </select>
                        <span
                          className="material-symbols-outlined creation-select__icone"
                          aria-hidden="true"
                        >
                          expand_more
                        </span>
                      </span>
                    </label>

                    <label className="creation-champ" htmlFor="plat-prix">
                      <span className="creation-champ__label">Prix en FCFA</span>
                      <span className="creation-prix">
                        <input
                          id="plat-prix"
                          name="prix"
                          className="creation-prix__champ"
                          type="text"
                          inputMode="numeric"
                          value={champs.prix}
                          onChange={(evenement) =>
                            changerPrix(evenement.target.value)
                          }
                          placeholder="8 500"
                        />
                        <span className="creation-prix__unite">FCFA</span>
                      </span>
                    </label>
                  </div>
                </div>

                <div className="creation-form__photo">
                  <span className="creation-champ__label">
                    Photo du plat (1:1)
                  </span>
                  <label className="creation-photo" htmlFor="plat-photo">
                    <input
                      id="plat-photo"
                      name="photo"
                      className="creation-photo__input"
                      type="file"
                      accept="image/*"
                      onChange={(evenement) =>
                        changerPhoto(evenement.target.files?.[0])
                      }
                    />
                    {photo ? (
                      <img className="creation-photo__apercu" src={photo} alt="" />
                    ) : (
                      <>
                        <span className="creation-photo__rond">
                          <span
                            className="material-symbols-outlined"
                            aria-hidden="true"
                          >
                            photo_camera
                          </span>
                        </span>
                        <span className="creation-photo__titre">Téléverser</span>
                        <span className="creation-photo__aide">
                          Format carré 1:1
                        </span>
                      </>
                    )}
                  </label>
                </div>
              </div>

              <label className="creation-champ" htmlFor="plat-description">
                <span className="creation-champ__label">
                  Description gourmande
                </span>
                <textarea
                  id="plat-description"
                  name="description"
                  className="creation-champ__saisie creation-champ__saisie--zone"
                  rows={3}
                  value={champs.description}
                  onChange={(evenement) =>
                    changerChamp('description', evenement.target.value)
                  }
                  placeholder="Décrivez les saveurs, la cuisson et les ingrédients phares..."
                />
              </label>

              <div className="creation-accompagnements">
                <div className="creation-champ__tete">
                  <span className="creation-champ__label">
                    Accompagnements proposés
                  </span>
                  <span className="creation-champ__aide">
                    Sélection multiple
                  </span>
                </div>

                <div className="creation-puces">
                  {accompagnementsDisponibles.map((nom) => {
                    const actif = accompagnements.includes(nom);
                    return (
                      <button
                        key={nom}
                        type="button"
                        className={`creation-puce${actif ? ' is-actif' : ''}`}
                        onClick={() => basculerAccompagnement(nom)}
                        aria-pressed={actif}
                      >
                        {actif ? (
                          <span
                            className="material-symbols-outlined"
                            aria-hidden="true"
                          >
                            check
                          </span>
                        ) : null}
                        {nom}
                      </button>
                    );
                  })}

                  {accompagnementsPersonnalises.map((item) => (
                    <span key={item.id} className="creation-puce creation-puce--perso">
                      <span className="creation-puce__point" aria-hidden="true" />
                      <span>{item.nom}</span>
                      {item.nouveau ? (
                        <span className="creation-puce__badge">Nouveau</span>
                      ) : null}
                      <button
                        type="button"
                        className="creation-puce__retirer"
                        aria-label={`Retirer ${item.nom}`}
                        onClick={() => retirerAccompagnementPersonnalise(item.id)}
                      >
                        <span className="material-symbols-outlined" aria-hidden="true">
                          close
                        </span>
                      </button>
                    </span>
                  ))}

                  <button
                    type="button"
                    className="creation-puce creation-puce--ajouter"
                    onClick={
                      panneauAccompagnement
                        ? annulerPanneauAccompagnement
                        : ouvrirPanneauAccompagnement
                    }
                  >
                    <span className="material-symbols-outlined" aria-hidden="true">
                      add
                    </span>
                    Créer un accompagnement
                  </button>
                </div>

                {panneauAccompagnement ? (
                  <div className="creation-nouveau">
                    <div className="creation-nouveau__champs">
                      <span
                        className="material-symbols-outlined creation-nouveau__icone"
                        aria-hidden="true"
                      >
                        add_circle
                      </span>
                      <input
                        id="nouvel-accompagnement"
                        name="nouvelAccompagnement"
                        className="creation-nouveau__nom"
                        type="text"
                        value={nouvelAccompagnement}
                        onChange={(evenement) =>
                          changerNouvelAccompagnement(evenement.target.value)
                        }
                        placeholder="Ex: Frites d'igname, Riz parfumé..."
                      />
                      <span className="creation-nouveau__prix">
                        <input
                          id="nouvel-accompagnement-prix"
                          name="nouveauPrixAccompagnement"
                          className="creation-nouveau__prix-champ"
                          type="text"
                          inputMode="numeric"
                          value={nouveauPrixAccompagnement}
                          onChange={(evenement) =>
                            changerNouveauPrix(evenement.target.value)
                          }
                          placeholder="+0"
                        />
                        <span className="creation-nouveau__unite">FCFA</span>
                      </span>
                    </div>
                    <button
                      type="button"
                      className="creation-nouveau__valider"
                      onClick={ajouterAccompagnementPersonnalise}
                    >
                      <span className="material-symbols-outlined" aria-hidden="true">
                        check
                      </span>
                      Ajouter
                    </button>
                  </div>
                ) : null}
              </div>

              <div className="creation-bas">
                <label className="creation-champ" htmlFor="plat-temps">
                  <span className="creation-champ__label">
                    Temps de préparation estimé
                  </span>
                  <span className="creation-temps">
                    <span
                      className="material-symbols-outlined creation-temps__icone"
                      aria-hidden="true"
                    >
                      schedule
                    </span>
                    <input
                      id="plat-temps"
                      name="temps"
                      className="creation-temps__champ"
                      type="text"
                      value={champs.temps}
                      onChange={(evenement) =>
                        changerChamp('temps', evenement.target.value)
                      }
                    />
                  </span>
                </label>

                <div className="creation-champ">
                  <span className="creation-champ__label">Options de service</span>
                  <div className="creation-options">
                    {optionsService.map((option) => (
                      <label
                        key={option.id}
                        className="creation-option"
                        htmlFor={`option-${option.id}`}
                      >
                        <input
                          id={`option-${option.id}`}
                          name={`option-${option.id}`}
                          className="creation-option__case"
                          type="checkbox"
                          checked={Boolean(options[option.id])}
                          onChange={() => basculerOption(option.id)}
                        />
                        <span className="creation-option__libelle">
                          {option.libelle}
                        </span>
                      </label>
                    ))}
                  </div>
                </div>
              </div>

              {confirmation ? (
                <p className="creation-confirmation" role="status">
                  <span className="material-symbols-outlined" aria-hidden="true">
                    check_circle
                  </span>
                  {confirmation}
                </p>
              ) : null}

              {erreur ? (
                <p className="creation-erreur" role="alert">
                  {erreur}
                </p>
              ) : null}

              <div className="creation-actions">
                <button type="submit" className="creation-soumettre">
                  <span className="material-symbols-outlined" aria-hidden="true">
                    send
                  </span>
                  Soumettre au gérant pour validation
                </button>
                <button
                  type="button"
                  className="creation-brouillon"
                  onClick={enregistrerBrouillon}
                >
                  Enregistrer en brouillon
                </button>
              </div>
            </form>
          </section>

          <aside className="creation-aside">
            <section className="creation-bloc">
              <div className="creation-bloc__tete">
                <div>
                  <span className="eyebrow eyebrow--gold">02 / Rendu Temps Réel</span>
                  <h2 className="creation-bloc__titre">
                    Aperçu carte client (Mobile)
                  </h2>
                </div>
                <span className="creation-live">Live</span>
              </div>

              <div className="creation-apercu-zone">
                <article className="creation-apercu">
                  <div className="creation-apercu__visuel">
                    {apercu.photo ? (
                      <img className="creation-apercu__img" src={apercu.photo} alt="" />
                    ) : (
                      <span className="creation-apercu__vide">
                        <span className="material-symbols-outlined" aria-hidden="true">
                          restaurant
                        </span>
                      </span>
                    )}
                    {apercu.signature ? (
                      <span className="creation-apercu__signature">
                        Plat Signature
                      </span>
                    ) : null}
                    <span className="creation-apercu__temps">
                      <span className="material-symbols-outlined" aria-hidden="true">
                        schedule
                      </span>
                      {apercu.temps}
                    </span>
                  </div>

                  <div className="creation-apercu__corps">
                    <h3 className="creation-apercu__titre">{apercu.nom}</h3>
                    <p className="creation-apercu__desc">{apercu.description}</p>
                    <p className="creation-apercu__sides">
                      {apercu.accompagnements
                        ? `Accompagnements : ${apercu.accompagnements}`
                        : 'Sans accompagnement'}
                    </p>
                    <div className="creation-apercu__pied">
                      <span className="creation-apercu__prix">
                        {apercu.prix} FCFA
                      </span>
                      <span className="creation-apercu__ajouter" aria-hidden="true">
                        <span className="material-symbols-outlined">add</span>
                      </span>
                    </div>
                  </div>
                </article>
              </div>
            </section>

            <section className="creation-bloc">
              <div className="creation-bloc__tete">
                <div>
                  <span className="eyebrow eyebrow--gold">03 / Suivi Cuisine</span>
                  <h2 className="creation-bloc__titre">
                    Propositions &amp; Plats récents
                  </h2>
                </div>
                <span className="creation-bloc__compte">
                  {platsRecents.length} plats
                </span>
              </div>

              <div className="creation-recents">
                {platsRecents.map((plat) => (
                  <div
                    key={plat.id}
                    className={`creation-recent${plat.epuise ? ' is-epuise' : ''}`}
                  >
                    <div className="creation-recent__gauche">
                      <img
                        className="creation-recent__img"
                        src={plat.image}
                        alt={plat.nom}
                        loading="lazy"
                      />
                      <div className="creation-recent__infos">
                        <p className="creation-recent__nom">{plat.nom}</p>
                        <div className="creation-recent__meta">
                          <span
                            className={`creation-recent__statut creation-recent__statut--${plat.statutTon}`}
                          >
                            <span
                              className="creation-recent__pastille"
                              aria-hidden="true"
                            />
                            {plat.statutLibelle}
                          </span>
                          <span className="creation-recent__prix">
                            {plat.prixAffiche} FCFA
                          </span>
                        </div>
                      </div>
                    </div>

                    <div className="creation-recent__actions">
                      <button
                        type="button"
                        className="creation-btn creation-btn--modifier"
                        onClick={() => modifierPlatRecent(plat.id)}
                      >
                        Modifier
                      </button>
                      {plat.actionLibelle ? (
                        <button
                          type="button"
                          className={`creation-btn creation-btn--${plat.actionTon}`}
                          onClick={() => basculerRuptureRecent(plat.id)}
                        >
                          {plat.actionLibelle}
                        </button>
                      ) : null}
                    </div>
                  </div>
                ))}
              </div>
            </section>
          </aside>
        </div>
      </main>

      <footer className="direction-pied">
        <span>Les Délices du Pays · Douala</span>
        <span>Système de Gestion Culinaire &amp; KDS</span>
      </footer>
    </div>
  );
}

import { useEffect, useState } from 'react';
import '../../../styles/screens/kds.css';
import EnTeteDirection from '../../components/EnTeteDirection';
import NotificationToggle from '../../components/NotificationToggle';
import KdsTicket from './KdsTicket';

function formaterHeure(date) {
  const heures = String(date.getHours()).padStart(2, '0');
  const minutes = String(date.getMinutes()).padStart(2, '0');
  const secondes = String(date.getSeconds()).padStart(2, '0');
  return `${heures}:${minutes}:${secondes}`;
}

/**
 * Espace Cuisine (KDS) : trois colonnes de tickets — à lancer, en
 * préparation, prêt au passe — avec minuteurs, urgences et boutons
 * d'avancement. Réutilise le chrome commun de l'espace Direction
 * (en-tête + pied) pour rester visuellement cohérent. Vue pure : l'état
 * et les actions viennent du contrôleur.
 */
export default function KdsView({
  session,
  kds,
  notificationsSupportees,
  notificationsActives,
  onBasculerNotifications,
  onOuvrirPersonnel,
  ongletActif,
  onChangerOnglet,
}) {
  const {
    filtresKds,
    filtreKds,
    etatsKds,
    etatKds,
    colonnesKds,
    legendeKds,
    changerFiltreKds,
    changerEtatKds,
    lancerPreparation,
    marquerPretPasse,
    servirEnSalle,
  } = kds;

  const [heure, setHeure] = useState(() => formaterHeure(new Date()));

  useEffect(() => {
    const minuteur = window.setInterval(
      () => setHeure(formaterHeure(new Date())),
      1000,
    );
    return () => window.clearInterval(minuteur);
  }, []);

  const actionsParColonne = {
    a_lancer: lancerPreparation,
    en_preparation: marquerPretPasse,
    pret_passe: servirEnSalle,
  };

  function basculerPleinEcran() {
    if (document.fullscreenElement) {
      document.exitFullscreen?.();
      return;
    }
    document.documentElement.requestFullscreen?.().catch(() => {});
  }

  return (
    <div className="direction-app">
      <EnTeteDirection
        session={session}
        onOuvrirPersonnel={onOuvrirPersonnel}
        ongletActif={ongletActif}
        onChangerOnglet={onChangerOnglet}
        titre="Les Délices du Pays · Écran Cuisine"
      />

      <main className="kds-main">
        <section className="kds-entete">
          <div className="kds-entete__bloc">
            <span className="eyebrow eyebrow--gold">
              04 / Écran Cuisine (KDS)
            </span>
            <h1 className="kds-entete__titre">Passe centrale de la brigade</h1>
            <p className="kds-entete__texte">
              Trois colonnes de tickets — à lancer, en préparation, prêt au
              passe — avec minuteurs, urgences et avancement en un geste.
            </p>
          </div>

          <div className="kds-entete__actions">
            <span className="kds-horloge">
              <span className="material-symbols-outlined" aria-hidden="true">
                schedule
              </span>
              {heure}
            </span>

            <button
              type="button"
              className="kds-icon-btn"
              onClick={basculerPleinEcran}
              aria-label="Basculer en plein écran"
              title="Plein écran"
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                fullscreen
              </span>
            </button>

            {notificationsSupportees ? (
              <NotificationToggle
                actives={notificationsActives}
                onBasculer={onBasculerNotifications}
              />
            ) : null}
          </div>
        </section>

        <section className="kds-filtres-barre">
          <nav className="kds-filtres" aria-label="Filtrer par catégorie">
            {filtresKds.map((filtre) => {
              const actif = filtre.id === filtreKds;
              return (
                <button
                  key={filtre.id}
                  type="button"
                  className={`kds-filtre${actif ? ' is-actif' : ''}`}
                  onClick={() => changerFiltreKds(filtre.id)}
                  aria-pressed={actif}
                >
                  {filtre.libelle}
                </button>
              );
            })}
          </nav>

          <nav
            className="kds-filtres kds-filtres--etat"
            aria-label="Filtrer par état"
          >
            <span className="kds-filtres__legende">État</span>
            {etatsKds.map((etat) => {
              const actif = etat.id === etatKds;
              return (
                <button
                  key={etat.id}
                  type="button"
                  className={`kds-filtre${actif ? ' is-actif' : ''}`}
                  onClick={() => changerEtatKds(etat.id)}
                  aria-pressed={actif}
                >
                  {etat.libelle}
                  <span className="kds-filtre__nombre">{etat.nombre}</span>
                </button>
              );
            })}
          </nav>
        </section>

        <div className="kds-colonnes">
          {colonnesKds.map((colonne) => (
            <section
              key={colonne.id}
              className={`kds-colonne kds-colonne--${colonne.couleur}`}
            >
              <header className="kds-colonne__entete">
                <span className="kds-colonne__point" aria-hidden="true" />
                <h2 className="kds-colonne__titre">{colonne.titre}</h2>
                <span className="kds-colonne__compteur">
                  {colonne.tickets.length}
                </span>
              </header>

              <div className="kds-colonne__liste">
                {colonne.tickets.length === 0 ? (
                  <p className="kds-colonne__vide">
                    Aucun ticket · {colonne.accroche}
                  </p>
                ) : (
                  colonne.tickets.map((ticket) => (
                    <KdsTicket
                      key={ticket.id}
                      ticket={ticket}
                      onAction={actionsParColonne[colonne.id]}
                    />
                  ))
                )}
              </div>
            </section>
          ))}
        </div>
      </main>

      <footer className="direction-pied kds-pied">
        <span>
          Les Délices du Pays · Système Cuisine &amp; Service • Akwa, Douala
        </span>
        <div className="kds-legende__statuts">
          <span className="kds-legende__statut">
            <span className="kds-legende__pastille kds-legende__pastille--ready" />
            Prêt : {legendeKds.prets}
          </span>
          <span className="kds-legende__statut">
            <span className="kds-legende__pastille kds-legende__pastille--prep" />
            En cuisson : {legendeKds.enCuisson}
          </span>
          <span className="kds-legende__statut">
            <span className="kds-legende__pastille kds-legende__pastille--crimson" />
            Urgent : {legendeKds.urgents}
          </span>
        </div>
      </footer>
    </div>
  );
}

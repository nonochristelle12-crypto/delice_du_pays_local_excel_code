import { useEffect, useState } from 'react';
import '../../../styles/screens/kds.css';
import { SERVICE_KDS } from '../../../models/kdsModel';
import NotificationToggle from '../../components/NotificationToggle';
import KdsTicket from './KdsTicket';

function formaterHeure(date) {
  const heures = String(date.getHours()).padStart(2, '0');
  const minutes = String(date.getMinutes()).padStart(2, '0');
  const secondes = String(date.getSeconds()).padStart(2, '0');
  return `${heures}:${minutes}:${secondes}`;
}

function initialesDe(nom = '') {
  return (
    nom
      .split(' ')
      .filter(Boolean)
      .map((mot) => mot[0])
      .slice(0, 2)
      .join('')
      .toUpperCase() || '?'
  );
}

/**
 * Espace Cuisine (KDS) : trois colonnes de tickets — à lancer, en
 * préparation, prêt au passe — avec minuteurs, urgences et boutons
 * d'avancement. Vue pure : l'état et les actions viennent du contrôleur.
 */
export default function KdsView({
  session,
  kds,
  notificationsSupportees,
  notificationsActives,
  onBasculerNotifications,
  onOuvrirPersonnel,
}) {
  const {
    filtresKds,
    filtreKds,
    etatsKds,
    etatKds,
    colonnesKds,
    metriquesKds,
    legendeKds,
    changerFiltreKds,
    changerEtatKds,
    lancerPreparation,
    marquerPretPasse,
    servirEnSalle,
    rappelerDernier,
    sonnerTicket,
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
    <div className="kds-app">
      <header className="kds-header">
        <div className="kds-marque">
          <span className="kds-marque__logo">DP</span>
          <div className="kds-marque__bloc">
            <span className="kds-marque__titre">KDS Cuisine</span>
            <span className="kds-marque__sous">Les Délices du Pays</span>
          </div>
        </div>

        <div className="kds-outils">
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

          <button
            type="button"
            className="kds-avatar"
            aria-label="Ouvrir la session du personnel"
            onClick={onOuvrirPersonnel}
          >
            {initialesDe(session?.nom)}
          </button>
        </div>

        <div className="kds-header__filtres">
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
        </div>
      </header>

      <main className="kds-main">
        <div className="kds-bandeau">
          <div className="kds-bandeau__service">
            <span className="kds-bandeau__passe">{SERVICE_KDS.passe}</span>
            <span className="kds-bandeau__sous">
              • {SERVICE_KDS.service}
            </span>
          </div>

          <div className="kds-bandeau__metriques">
            <span className="kds-chip">
              {metriquesKds.actives} commande
              {metriquesKds.actives > 1 ? 's' : ''} active
              {metriquesKds.actives > 1 ? 's' : ''}
            </span>
            <span className="kds-chip kds-chip--or">
              Moyenne préparation : {metriquesKds.moyennePreparation}m
            </span>
          </div>

          <div className="kds-bandeau__actions">
            <button
              type="button"
              className="kds-bouton kds-bouton--clair"
              onClick={sonnerTicket}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                volume_up
              </span>
              Sonnerie ticket
            </button>
            <button
              type="button"
              className="kds-bouton kds-bouton--or"
              onClick={rappelerDernier}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                history
              </span>
              Rappeler dernier sorti
            </button>
          </div>
        </div>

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

      <footer className="kds-legende">
        <span className="kds-legende__mention">
          © Les Délices du Pays Douala — Système KDS tactile brigade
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

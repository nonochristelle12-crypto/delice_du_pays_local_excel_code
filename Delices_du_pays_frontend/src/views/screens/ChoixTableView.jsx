/**
 * Écran 1 — Choix de la table (entrée par QR code).
 * Vue pure : reçoit les tables, la sélection et les handlers du contrôleur.
 */
import '../../styles/screens/choix-table.css';
import logo from '../../assets/Gold_logo_on_black_d35a2bfe.jpg';
import ConfirmDialog from '../components/ConfirmDialog';

export default function ChoixTableView({
  tables,
  tableSelectionnee,
  tableActuelle,
  confirmationChangement,
  sessionPersonnel,
  roleSessionPersonnel,
  ouvertureEnCours = false,
  erreurSession = '',
  onSelectionner,
  onConfirmer,
  onConfirmerChangement,
  onAnnulerChangement,
  onOuvrirPersonnel,
}) {
  const tableCourante =
    tables.find((table) => table.numero === tableSelectionnee) ?? tables[0];

  return (
    <div className="screen table-screen">
      <section className="brand-hero" aria-labelledby="titre-table">
        <div className="brand-hero__icon">
          <img src={logo} alt="Logo Les Délices du Pays" />
        </div>
        <span className="eyebrow">Les Délices du Pays</span>
        <h2 className="page-title" id="titre-table">
          Votre Table
        </h2>
      </section>

      <section className="qr-card" aria-live="polite">
        <div className="qr-card__icon">
          <span className="material-symbols-outlined" aria-hidden="true">
            qr_code_scanner
          </span>
        </div>
        <div>
          <div className="qr-card__status">
            <span className="status-dot" aria-hidden="true" />
            <span className="eyebrow eyebrow--gold">
              {ouvertureEnCours ? 'Ouverture de la session' : 'Détecté par QR'}
            </span>
          </div>
          <p className="qr-card__table">
            Table {tableCourante.numero} · {tableCourante.nom}
          </p>
        </div>
      </section>

      {erreurSession ? (
        <p className="session-alert" role="alert">
          <span className="material-symbols-outlined" aria-hidden="true">
            error
          </span>
          {erreurSession}
        </p>
      ) : null}

      <div className="tables-grid" role="group" aria-label="Choix de la table">
        {tables.map((table) => {
          const active = table.numero === tableSelectionnee;

          return (
            <button
              key={table.numero}
              type="button"
              className={`table-card${active ? ' table-card--active' : ''}`}
              onClick={() => onSelectionner(table.numero)}
              aria-pressed={active}
              aria-label={`Table ${table.numero}, ${table.nom}, ${table.capacite} personnes${active ? ', sélectionnée' : ''}`}
            >
              <span className="table-card__top">
                <span className="table-card__number">{table.numero}</span>
                <span
                  className={`table-badge${active ? ' table-badge--active' : ''}`}
                >
                  {active ? (
                    <span
                      className="material-symbols-outlined"
                      aria-hidden="true"
                    >
                      check
                    </span>
                  ) : null}
                  {active ? 'Choix' : 'Libre'}
                </span>
              </span>
              <span className="table-card__name">{table.nom}</span>
              <span className="table-card__capacity">
                {table.capacite} pers
              </span>
            </button>
          );
        })}
      </div>

      <button
        type="button"
        className="btn btn--primary btn--block btn--confirm"
        onClick={onConfirmer}
        disabled={ouvertureEnCours}
        aria-busy={ouvertureEnCours}
      >
        <span className="material-symbols-outlined" aria-hidden="true">
          {ouvertureEnCours ? 'hourglass_top' : 'restaurant'}
        </span>
        <span>
          {ouvertureEnCours
            ? 'Ouverture de la table…'
            : `Confirmer la Table ${tableSelectionnee}`}
        </span>
      </button>

      <button
        type="button"
        className={`staff-entry${sessionPersonnel ? ' staff-entry--active' : ''}`}
        onClick={onOuvrirPersonnel}
        aria-haspopup="dialog"
      >
        <span className="staff-entry__icon" aria-hidden="true">
          <span className="material-symbols-outlined">
            {sessionPersonnel ? 'verified_user' : 'badge'}
          </span>
        </span>
        <span className="staff-entry__text">
          <span className="staff-entry__title">
            {sessionPersonnel
              ? `Connecté · ${sessionPersonnel.nom}`
              : 'Espace personnel'}
          </span>
          <span className="staff-entry__hint">
            {sessionPersonnel && roleSessionPersonnel
              ? `${roleSessionPersonnel.libelle} · Gérer la session`
              : 'Serveurs · Cuisine · Direction'}
          </span>
        </span>
        <span
          className="material-symbols-outlined staff-entry__arrow"
          aria-hidden="true"
        >
          arrow_forward_ios
        </span>
      </button>

      <ConfirmDialog
        ouvert={Boolean(confirmationChangement)}
        titre="Changer de table ?"
        icone="swap_horiz"
        libelleConfirmer="Changer de table"
        onConfirmer={onConfirmerChangement}
        onAnnuler={onAnnulerChangement}
      >
        <p>
          Vous êtes actuellement à la{' '}
          <strong>Table {tableActuelle.numero}</strong>. Confirmer le passage à
          la <strong>Table {confirmationChangement?.numero}</strong> ?
        </p>
      </ConfirmDialog>
    </div>
  );
}

import logo from '../../assets/Gold_logo_on_black_d35a2bfe.jpg';
import NotificationToggle from './NotificationToggle';

/**
 * En-tête persistant : table active, installation de l'app, notifications,
 * appel serveur et logo de la maison. Composant de présentation pur
 * (props + événements).
 */
export default function AppHeader({
  table,
  installation,
  notificationsSupportees,
  notificationsActives,
  onOuvrirTable,
  onAppelerServeur,
  onBasculerNotifications,
  onInstallerApplication,
}) {
  return (
    <header className="app-header">
      <div className="app-header__inner">
        <div className="app-header__left">
          <button
            type="button"
            className="table-pill"
            onClick={onOuvrirTable}
            aria-label={`Changer de table, actuellement table ${table.numero}`}
          >
            <span className="status-dot" aria-hidden="true" />
            <span>Table {table.numero}</span>
          </button>
        </div>

        <div className="app-header__actions">
          <button
            type="button"
            className="call-waiter"
            onClick={onAppelerServeur}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              room_service
            </span>
            <span>Appeler serveur</span>
          </button>
          {notificationsSupportees ? (
            <NotificationToggle
              actives={notificationsActives}
              onBasculer={onBasculerNotifications}
            />
          ) : null}
          {!installation.estInstallee ? (
            <button
              type="button"
              className="install-shortcut"
              onClick={onInstallerApplication}
              aria-label="Télécharger l’application"
              title="Télécharger l’application"
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                install_mobile
              </span>
            </button>
          ) : null}
          <span className="app-avatar" aria-hidden="true">
            <img src={logo} alt="" />
          </span>
        </div>
      </div>
    </header>
  );
}

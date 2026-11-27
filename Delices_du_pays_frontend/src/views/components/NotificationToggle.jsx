/**
 * Bouton d'activation des notifications push. Vue pure : l'état et l'action
 * viennent du contrôleur.
 */
export default function NotificationToggle({ actives, onBasculer }) {
  const libelle = actives
    ? 'Désactiver les notifications'
    : 'Activer les notifications';

  return (
    <button
      type="button"
      className={`notif-toggle${actives ? ' notif-toggle--actif' : ''}`}
      onClick={onBasculer}
      aria-pressed={actives}
      aria-label={libelle}
      title={libelle}
    >
      <span className="material-symbols-outlined" aria-hidden="true">
        {actives ? 'notifications_active' : 'notifications_off'}
      </span>
    </button>
  );
}

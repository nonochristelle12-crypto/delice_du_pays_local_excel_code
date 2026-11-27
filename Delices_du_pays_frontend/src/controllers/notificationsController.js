import { useCallback, useState } from 'react';
import {
  activerNotifications,
  afficherNotification,
  desactiverNotifications,
  getEtatNotifications,
} from '../models/notificationModel';

/**
 * Contrôleur des notifications : état (support, permission, activation) et
 * actions d'activation/désactivation. Aucun rendu ici.
 */
export function useNotificationsController({ afficherToast }) {
  const [etat, setEtat] = useState(() => getEtatNotifications());

  const activer = useCallback(async () => {
    const suivant = await activerNotifications();
    setEtat(suivant);

    if (suivant.actives) {
      afficherToast('Notifications activées sur cet appareil');
      afficherNotification({
        titre: 'Notifications activées',
        corps:
          'Vous serez averti du suivi de vos commandes et des appels en salle.',
        tag: 'delices-activation',
        forcer: true,
      });
      return;
    }

    if (suivant.permission === 'denied') {
      afficherToast(
        'Notifications bloquées : autorisez-les dans les réglages du navigateur.',
      );
      return;
    }

    afficherToast('Notifications indisponibles sur cet appareil.');
  }, [afficherToast]);

  const desactiver = useCallback(async () => {
    const suivant = await desactiverNotifications();
    setEtat(suivant);
    afficherToast('Notifications désactivées');
  }, [afficherToast]);

  const basculer = useCallback(
    () => (etat.actives ? desactiver() : activer()),
    [etat.actives, activer, desactiver],
  );

  return {
    notificationsSupportees: etat.supportees,
    notificationsActives: etat.actives,
    permissionNotifications: etat.permission,
    basculerNotifications: basculer,
  };
}

/**
 * Notifications push : droit d'affichage, abonnement et envoi local.
 *
 * Seule la moitié « client » du protocole Web Push est préparée ici : la
 * réception (via le service worker, `public/push-sw.js`) fonctionne même
 * application fermée. L'émission d'une push app fermée nécessite un serveur
 * d'envoi (clés VAPID) qui n'existe pas encore. Aucun JSX dans ce modèle.
 */

export const CLE_NOTIFICATIONS = 'delices-notifications';
export const CLE_ABONNEMENT_PUSH = 'delices-push-abonnement';

// Clé publique VAPID fournie au build (`VITE_VAPID_PUBLIC_KEY`). Sans elle,
// aucun abonnement push n'est créé : il ne servirait à rien sans serveur.
const CLE_PUBLIQUE_VAPID = import.meta.env.VITE_VAPID_PUBLIC_KEY ?? '';

const ICONE_NOTIFICATION = '/icons/icon-192.png';

export function notificationsSupportees() {
  return (
    typeof window !== 'undefined' &&
    'Notification' in window &&
    'serviceWorker' in navigator
  );
}

export function getPermissionNotifications() {
  if (!notificationsSupportees()) return 'indisponible';
  return Notification.permission;
}

function lirePreferences() {
  try {
    const brut = window.localStorage.getItem(CLE_NOTIFICATIONS);
    if (!brut) return { actives: false };

    const donnees = JSON.parse(brut);
    return { actives: donnees?.actives === true };
  } catch {
    return { actives: false };
  }
}

function ecrirePreferences(preferences) {
  try {
    window.localStorage.setItem(CLE_NOTIFICATIONS, JSON.stringify(preferences));
  } catch {
    /* Stockage indisponible : le choix reste en mémoire. */
  }
}

/** Vrai si l'utilisateur a activé les notifications et accordé le droit. */
export function notificationsActives() {
  return (
    lirePreferences().actives && getPermissionNotifications() === 'granted'
  );
}

export function getEtatNotifications() {
  return {
    supportees: notificationsSupportees(),
    permission: getPermissionNotifications(),
    actives: notificationsActives(),
  };
}

function urlBase64VersUint8Array(base64) {
  const reste = base64.length % 4;
  const complete = base64 + '='.repeat(reste ? 4 - reste : 0);
  const normalise = complete.replace(/-/g, '+').replace(/_/g, '/');
  const brut = window.atob(normalise);
  const octets = new Uint8Array(brut.length);

  for (let index = 0; index < brut.length; index += 1) {
    octets[index] = brut.charCodeAt(index);
  }

  return octets;
}

async function abonnerPush() {
  if (!CLE_PUBLIQUE_VAPID) return null;

  const enregistrement = await navigator.serviceWorker.ready;
  const abonnement = await enregistrement.pushManager.subscribe({
    userVisibleOnly: true,
    applicationServerKey: urlBase64VersUint8Array(CLE_PUBLIQUE_VAPID),
  });

  try {
    window.localStorage.setItem(
      CLE_ABONNEMENT_PUSH,
      JSON.stringify(abonnement),
    );
  } catch {
    /* Stockage indisponible : l'abonnement reste actif en mémoire. */
  }

  return abonnement;
}

async function desabonnerPush() {
  try {
    const enregistrement = await navigator.serviceWorker.ready;
    const abonnement = await enregistrement.pushManager.getSubscription();
    if (abonnement) await abonnement.unsubscribe();
  } catch {
    /* Rien à désabonner. */
  }

  try {
    window.localStorage.removeItem(CLE_ABONNEMENT_PUSH);
  } catch {
    /* Stockage indisponible. */
  }
}

/** Demande le droit d'afficher des notifications et prépare l'abonnement. */
export async function activerNotifications() {
  if (!notificationsSupportees()) return getEtatNotifications();

  let permission = Notification.permission;
  if (permission === 'default') {
    permission = await Notification.requestPermission();
  }

  if (permission === 'granted') {
    try {
      await abonnerPush();
    } catch {
      /* Échec de l'abonnement push : les notifications locales restent
         disponibles. */
    }
    ecrirePreferences({ actives: true });
  }

  return getEtatNotifications();
}

export async function desactiverNotifications() {
  await desabonnerPush();
  ecrirePreferences({ actives: false });
  return getEtatNotifications();
}

/**
 * Affiche une notification via le service worker. Sans droit accordé ou sans
 * activation, l'appel est ignoré silencieusement : aucune demande de
 * permission n'est déclenchée par un événement de fond.
 */
export async function afficherNotification({
  titre,
  corps,
  tag,
  url = '/',
  forcer = false,
}) {
  if (!notificationsSupportees()) return false;
  if (getPermissionNotifications() !== 'granted') return false;
  if (!forcer && !notificationsActives()) return false;

  try {
    const enregistrement = await navigator.serviceWorker.ready;
    await enregistrement.showNotification(titre, {
      body: corps,
      icon: ICONE_NOTIFICATION,
      badge: ICONE_NOTIFICATION,
      tag,
      data: { url },
    });
    return true;
  } catch {
    return false;
  }
}

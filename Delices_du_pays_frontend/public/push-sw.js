/**
 * Notifications push dans le service worker.
 *
 * Ce fichier est importé par le service worker généré par Workbox
 * (option `workbox.importScripts` de vite.config.js). Il prend le relais même
 * lorsque l'onglet est fermé : le navigateur réveille le service worker à la
 * réception d'une push, puis affiche la notification.
 */

const ICONE_NOTIFICATION = '/icons/icon-192.png';

self.addEventListener('push', (evenement) => {
  let donnees = {};

  try {
    donnees = evenement.data ? evenement.data.json() : {};
  } catch {
    donnees = { corps: evenement.data ? evenement.data.text() : '' };
  }

  const titre = donnees.titre || 'Délices du Pays';
  const options = {
    body: donnees.corps || 'Nouvelle information de la maison.',
    icon: ICONE_NOTIFICATION,
    badge: ICONE_NOTIFICATION,
    tag: donnees.tag || 'delices',
    data: { url: donnees.url || '/' },
  };

  evenement.waitUntil(self.registration.showNotification(titre, options));
});

self.addEventListener('notificationclick', (evenement) => {
  evenement.notification.close();

  const cible = (evenement.notification.data && evenement.notification.data.url) || '/';

  evenement.waitUntil(
    self.clients
      .matchAll({ type: 'window', includeUncontrolled: true })
      .then((fenetres) => {
        const existante = fenetres.find((fenetre) =>
          fenetre.url.includes(self.location.origin),
        );

        if (existante) {
          existante.navigate(cible);
          return existante.focus();
        }

        return self.clients.openWindow(cible);
      }),
  );
});

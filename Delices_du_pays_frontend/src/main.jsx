import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { registerSW } from 'virtual:pwa-register';
// Polices auto-hébergées (public/fonts) : aucun appel à Google Fonts.
import './styles/fonts.css';
import './index.css';
import App from './App';

// Le service worker doit rester enregistré (PWA autoUpdate).
registerSW({ immediate: true });

// En dev, aucun service worker n'est enregistré (devOptions.enabled = false).
// Un ancien SW de dev resterait sinon actif et servirait un index.html périmé
// (polices Google bloquantes, anciens styles) sans jamais se mettre à jour.
if (import.meta.env.DEV && 'serviceWorker' in navigator) {
  navigator.serviceWorker
    .getRegistrations()
    .then((inscriptions) => inscriptions.forEach((i) => i.unregister()))
    .catch(() => {});
  if ('caches' in window) {
    caches
      .keys()
      .then((cles) =>
        Promise.all(
          cles
            .filter((cle) => cle.startsWith('workbox-') || cle === 'images-cache')
            .map((cle) => caches.delete(cle)),
        ),
      )
      .catch(() => {});
  }
}

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>,
);

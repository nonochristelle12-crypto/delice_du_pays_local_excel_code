import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'
import { VitePWA } from 'vite-plugin-pwa'

// https://vite.dev/config/
// Le front appelle l'API en relatif (/api, /kds) : en dev et en preview, Vite
// relaie vers le backend. Cela évite le CORS et permet d'ouvrir l'app depuis
// un téléphone (IP locale ou tunnel HTTPS), comme le fait nginx en production.
//
// Le backend applique sa propre liste d'origines CORS et répond 403 dès qu'un
// en-tête `Origin` inconnu arrive (cas d'un tunnel ou d'une IP locale). Comme
// le navigateur voit une requête de même origine, on retire cet en-tête avant
// de transmettre : le backend la traite alors comme une requête directe.
function retirerOrigine(proxy) {
  proxy.on('proxyReq', (proxyReq) => proxyReq.removeHeader('origin'));
}

const proxyBackend = {
  '/api': {
    target: 'http://localhost:8080',
    changeOrigin: true,
    configure: retirerOrigine,
  },
  '/kds': {
    target: 'http://localhost:8080',
    changeOrigin: true,
    ws: true,
    configure: retirerOrigine,
  },
};

export default defineConfig({
  // Tunnels HTTPS de test (accès depuis un téléphone) : Vite refuse par défaut
  // les Host inconnus (protection DNS rebinding) et renvoie une 403.
  server: {
    allowedHosts: ['.lhr.life', '.serveousercontent.com'],
    proxy: proxyBackend,
  },
  preview: {
    proxy: proxyBackend,
  },
  plugins: [
    react(),
    VitePWA({
      registerType: 'autoUpdate',
      includeAssets: ['favicon.svg', 'icons.svg'],
      manifest: {
        name: 'Délices du Pays',
        short_name: 'Délices',
        description: "Découvrez les saveurs authentiques de nos plats du pays",
        theme_color: '#2B1A12',
        background_color: '#F8F4EA',
        display: 'standalone',
        orientation: 'portrait',
        scope: '/',
        start_url: '/',
        icons: [
          {
            src: 'icons/icon-192.png',
            sizes: '192x192',
            type: 'image/png',
          },
          {
            src: 'icons/icon-512.png',
            sizes: '512x512',
            type: 'image/png',
          },
          {
            src: 'icons/icon-maskable-512.png',
            sizes: '512x512',
            type: 'image/png',
            purpose: 'maskable',
          },
        ],
        categories: ['food', 'lifestyle'],
        lang: 'fr',
        dir: 'ltr',
      },
      workbox: {
        // Toutes les images locales sont précachées au premier chargement :
        // elles ne sont ensuite plus jamais retéléchargées.
        globPatterns: ['**/*.{js,css,html,svg,png,jpg,jpeg,webp,avif,ico,woff2}'],
        cleanupOutdatedCaches: true,
        // Gestion des notifications push (public/push-sw.js) importée par le
        // service worker généré : reçues même quand l'application est fermée.
        importScripts: ['push-sw.js'],
        runtimeCaching: [
          // L'API et le temps réel ne doivent jamais être servis depuis le
          // cache : une réponse périmée (menu, commande, session) serait pire
          // qu'une erreur réseau.
          {
            urlPattern: ({ url }) => url.pathname.startsWith('/api/'),
            handler: 'NetworkOnly',
          },
          {
            urlPattern: ({ url }) => url.pathname.startsWith('/kds'),
            handler: 'NetworkOnly',
          },
          {
            urlPattern: ({ request }) => request.destination === 'image',
            handler: 'CacheFirst',
            options: {
              cacheName: 'images-cache',
              expiration: {
                maxEntries: 100,
                maxAgeSeconds: 60 * 60 * 24 * 365,
              },
              cacheableResponse: { statuses: [0, 200] },
            },
          },
        ],
      },
      devOptions: {
        // Pas de service worker en développement : le SW de dev précache
        // index.html avec une révision figée et sert ensuite une version
        // périmée (anciens <link> de polices, anciens styles) sans se mettre
        // à jour. Le PWA, l'offline et le push se testent avec
        // `npm run build && npm run preview`.
        enabled: false,
        type: 'module',
      },
    }),
  ],
})
// Serveur statique minimal pour la production (Railway, VPS, local).
// Aucune dépendance : sert `dist/` et renvoie `index.html` pour les routes SPA.
import { createReadStream, promises as fs } from 'node:fs'
import { createServer } from 'node:http'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const RACINE = path.dirname(fileURLToPath(import.meta.url))
const DIST = path.join(RACINE, 'dist')
const PORT = Number(process.env.PORT) || 8080
const HOST = process.env.HOST || '0.0.0.0'

const TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.mjs': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.webmanifest': 'application/manifest+json; charset=utf-8',
  '.map': 'application/json; charset=utf-8',
  '.xml': 'application/xml; charset=utf-8',
  '.txt': 'text/plain; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.avif': 'image/avif',
  '.gif': 'image/gif',
  '.ico': 'image/x-icon',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2',
  '.ttf': 'font/ttf',
  '.otf': 'font/otf',
}

function typeContenu(chemin) {
  return TYPES[path.extname(chemin).toLowerCase()] ?? 'application/octet-stream'
}

function cacheControle(chemin) {
  const relatif = path.relative(DIST, chemin).split(path.sep).join('/')

  // Le HTML, le manifest et le service worker doivent toujours être revalidés,
  // sinon un nouveau déploiement peut rester invisible derrière le cache.
  if (
    relatif === 'index.html' ||
    relatif === 'manifest.webmanifest' ||
    relatif === 'sw.js' ||
    relatif === 'registerSW.js'
  ) {
    return 'no-cache'
  }

  // Les fichiers de `assets/` sont hachés par Vite : cache long sans risque.
  if (relatif.startsWith('assets/')) {
    return 'public, max-age=31536000, immutable'
  }

  return 'public, max-age=3600'
}

async function statFichier(chemin) {
  try {
    const stats = await fs.stat(chemin)
    return stats.isFile() ? stats : null
  } catch {
    return null
  }
}

async function resoudreFichier(cheminUrl) {
  const decode = decodeURIComponent(cheminUrl)
  const relatif = decode === '/' ? 'index.html' : decode.replace(/^\/+/, '')
  const cible = path.resolve(DIST, relatif)

  // Empêche toute sortie de `dist/` via `..` ou un chemin absolu.
  if (cible !== DIST && !cible.startsWith(DIST + path.sep)) {
    return null
  }

  const stats = await statFichier(cible)
  return stats ? { chemin: cible, stats } : null
}

function envoyer(req, res, chemin, stats, code = 200) {
  res.writeHead(code, {
    'Content-Type': typeContenu(chemin),
    'Content-Length': stats.size,
    'Cache-Control': cacheControle(chemin),
    'Last-Modified': stats.mtime.toUTCString(),
    'X-Content-Type-Options': 'nosniff',
  })

  if (req.method === 'HEAD') {
    res.end()
    return
  }

  const flux = createReadStream(chemin)
  flux.on('error', () => {
    if (!res.headersSent) {
      res.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' })
    }
    res.end('Erreur de lecture du fichier.')
  })
  flux.pipe(res)
}

const serveur = createServer(async (req, res) => {
  try {
    if (req.method !== 'GET' && req.method !== 'HEAD') {
      res.writeHead(405, {
        Allow: 'GET, HEAD',
        'Content-Type': 'text/plain; charset=utf-8',
      })
      res.end('Méthode non autorisée.')
      return
    }

    const url = new URL(req.url ?? '/', `http://${req.headers.host ?? 'localhost'}`)

    // Sonde de santé pour Railway (et supervision).
    if (url.pathname === '/health') {
      res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8' })
      res.end(JSON.stringify({ status: 'ok' }))
      return
    }

    let fichier = await resoudreFichier(url.pathname)

    // Repli SPA : une route sans extension (ex. /menu) reçoit index.html.
    // Un asset manquant (ex. /assets/x.js) reste un vrai 404.
    if (!fichier && !path.extname(url.pathname)) {
      fichier = await resoudreFichier('/index.html')
    }

    if (!fichier) {
      res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' })
      res.end('Page introuvable.')
      return
    }

    envoyer(req, res, fichier.chemin, fichier.stats)
  } catch (erreur) {
    console.error('Erreur de requête :', erreur)
    if (!res.headersSent) {
      res.writeHead(500, { 'Content-Type': 'text/plain; charset=utf-8' })
    }
    res.end('Erreur interne.')
  }
})

async function demarrer() {
  const index = await statFichier(path.join(DIST, 'index.html'))

  if (!index) {
    console.error(
      'Le dossier dist/ est absent ou incomplet. Lancez `npm run build` avant `npm start`.',
    )
    process.exit(1)
  }

  serveur.listen(PORT, HOST, () => {
    console.log(`Délices du Pays : http://${HOST}:${PORT}`)
  })
}

function arreter(signal) {
  console.log(`\n${signal} reçu, arrêt du serveur…`)
  serveur.close(() => process.exit(0))
  setTimeout(() => process.exit(1), 5000).unref()
}

process.on('SIGTERM', () => arreter('SIGTERM'))
process.on('SIGINT', () => arreter('SIGINT'))

demarrer()

// Recette « front -> back » : rejoue exactement le parcours que la PWA doit faire.
// Usage : node scripts/smoke-front-back.mjs
// Prérequis : stack Docker démarrée (backend sur http://localhost:8080).
// Ce script ne modifie pas le front : il prouve que l'API répond aux besoins du front.

const BASE = process.env.BASE_URL ?? 'http://localhost:8080';
const ORIGINE_FRONT = process.env.FRONT_ORIGIN ?? 'http://localhost:5173';

let ok = 0;
let ko = 0;

function verifier(nom, condition, detail = '') {
  if (condition) {
    ok += 1;
    console.log(`  OK   ${nom}${detail ? ` (${detail})` : ''}`);
  } else {
    ko += 1;
    console.log(`  ECHEC ${nom}${detail ? ` (${detail})` : ''}`);
  }
}

async function appel(methode, chemin, { token, body, headers = {} } = {}) {
  const entetes = { Accept: 'application/json', ...headers };
  if (body !== undefined) entetes['Content-Type'] = 'application/json';
  if (token) entetes.Authorization = `Bearer ${token}`;

  const reponse = await fetch(`${BASE}${chemin}`, {
    method: methode,
    headers: entetes,
    body: body === undefined ? undefined : JSON.stringify(body),
  });

  const texte = await reponse.text();
  let json = null;
  try {
    json = texte ? JSON.parse(texte) : null;
  } catch {
    /* réponse non JSON (image, texte) */
  }
  return { statut: reponse.status, json, texte, entetes: reponse.headers };
}

function premierPlatDisponible(menu) {
  for (const groupe of menu.categories ?? []) {
    for (const entree of groupe.dishes ?? []) {
      const plat = entree.dish ?? entree;
      if (plat?.available && plat?.published) return { plat, options: entree.options ?? [] };
    }
  }
  return null;
}

console.log(`\nRecette front -> back sur ${BASE}\n`);

// 1. CORS : le navigateur du front (5173) doit être autorisé
const preflight = await fetch(`${BASE}/api/menu`, {
  method: 'OPTIONS',
  headers: {
    Origin: ORIGINE_FRONT,
    'Access-Control-Request-Method': 'GET',
  },
});
verifier(
  'CORS preflight depuis le front',
  preflight.status === 204 || preflight.status === 200,
  `HTTP ${preflight.status}`,
);
verifier(
  'en-tête Access-Control-Allow-Origin',
  preflight.headers.get('access-control-allow-origin') === ORIGINE_FRONT ||
    preflight.headers.get('access-control-allow-origin') === '*',
  preflight.headers.get('access-control-allow-origin') ?? 'absent',
);

// 2. Menu public
const menu = await appel('GET', '/api/menu');
verifier('GET /api/menu', menu.statut === 200, `HTTP ${menu.statut}`);
const choix = premierPlatDisponible(menu.json ?? {});
verifier('au moins un plat publié et disponible', Boolean(choix));
if (!choix) {
  console.log('\nAucun plat disponible : impossible de poursuivre.\n');
  process.exit(1);
}
const { plat, options } = choix;
console.log(`       plat retenu : ${plat.name} (${plat.price} FCFA)`);

// 3. Ouverture de session client (QR / choix de table)
const session = await appel('POST', '/api/client/session/open', { body: { tableNumber: 1 } });
verifier('POST /api/client/session/open', session.statut === 200 || session.statut === 201, `HTTP ${session.statut}`);
verifier('jeton de session renvoyé', Boolean(session.json?.token));
if (!session.json?.token) {
  console.log('\nSession non ouverte : arrêt.\n');
  process.exit(1);
}
const jetonSession = session.json.token;

// 4. Commande client
const panier = {
  notes: 'Recette front-back',
  items: [
    {
      dishId: plat.id,
      quantity: 1,
      optionIds: options.slice(0, 1).map((o) => o.id),
      notes: '',
    },
  ],
  clientRequestId: `smoke-${Date.now()}`,
};
const commande = await appel('POST', '/api/client/orders', { token: jetonSession, body: panier });
verifier('POST /api/client/orders', commande.statut === 201, `HTTP ${commande.statut}`);
verifier('commande créée avec un identifiant', Boolean(commande.json?.id));
if (!commande.json?.id) {
  console.log('\nCommande non créée : arrêt.\n');
  process.exit(1);
}
const commandeId = commande.json.id;

// 5. Suivi client
const suivi = await appel('GET', `/api/client/orders/${commandeId}`, { token: jetonSession });
verifier('GET /api/client/orders/{id}', suivi.statut === 200 && suivi.json?.id === commandeId, `HTTP ${suivi.statut}`);
verifier('statut initial PENDING', suivi.json?.status === 'PENDING', suivi.json?.status ?? '?');

// 6. Connexion du personnel (un serveur : l'admin ne pilote pas les commandes)
const login = await appel('POST', '/api/auth/login', {
  body: { email: 'serveur1@lesdelicesdupays.cm', password: 'Delices2026!' },
});
verifier('POST /api/auth/login (serveur)', login.statut === 200 && Boolean(login.json?.accessToken), `HTTP ${login.statut}`);

// 7. Transition de statut par le personnel (si le compte de démonstration existe)
if (login.json?.accessToken) {
  const jetonServeur = login.json.accessToken;
  const transition = await appel('PATCH', `/api/staff/orders/${commandeId}/status`, {
    token: jetonServeur,
    body: { status: 'SENT_TO_KITCHEN' },
  });
  verifier('PATCH /api/staff/orders/{id}/status (serveur)', transition.statut === 200, `HTTP ${transition.statut}`);
  verifier('le serveur voit SENT_TO_KITCHEN', transition.json?.status === 'SENT_TO_KITCHEN', transition.json?.status ?? '?');

  const masque = await appel('GET', `/api/client/orders/${commandeId}`, { token: jetonSession });
  verifier('SENT_TO_KITCHEN reste masqué au client (PENDING)', masque.json?.status === 'PENDING', masque.json?.status ?? '?');

  const loginCuisinier = await appel('POST', '/api/auth/login', {
    body: { email: 'cuisinier1@lesdelicesdupays.cm', password: 'Delices2026!' },
  });
  verifier('POST /api/auth/login (cuisinier)', loginCuisinier.statut === 200 && Boolean(loginCuisinier.json?.accessToken), `HTTP ${loginCuisinier.statut}`);

  if (loginCuisinier.json?.accessToken) {
    const preparation = await appel('PATCH', `/api/staff/orders/${commandeId}/status`, {
      token: loginCuisinier.json.accessToken,
      body: { status: 'PREPARING' },
    });
    verifier('PATCH .../status (cuisinier -> PREPARING)', preparation.statut === 200, `HTTP ${preparation.statut}`);

    const apres = await appel('GET', `/api/client/orders/${commandeId}`, { token: jetonSession });
    verifier('le client voit PREPARING', apres.json?.status === 'PREPARING', apres.json?.status ?? '?');
  }
} else {
  console.log('       (transitions ignorées : compte de démonstration absent)');
}

// 8. Annulation client sur une seconde commande
const seconde = await appel('POST', '/api/client/orders', {
  token: jetonSession,
  body: { ...panier, clientRequestId: `smoke-annulation-${Date.now()}` },
});
if (seconde.json?.id) {
  const annulation = await appel('POST', `/api/client/orders/${seconde.json.id}/cancel`, { token: jetonSession });
  verifier('POST /api/client/orders/{id}/cancel', annulation.statut === 200, `HTTP ${annulation.statut}`);
  verifier('commande annulée', annulation.json?.status === 'CANCELLED', annulation.json?.status ?? '?');
} else {
  verifier('seconde commande créée pour tester l’annulation', false, `HTTP ${seconde.statut}`);
}

console.log(`\nRésultat : ${ok} OK, ${ko} échec(s)\n`);
process.exit(ko === 0 ? 0 : 1);

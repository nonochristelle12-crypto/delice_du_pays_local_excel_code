// Smoke test Sprint 3 : idempotence des commandes + diffusion STOMP staff/client.
// À lancer avec Node 22+ (WebSocket global), stack Docker démarrée sur http://localhost.

const BASE = 'http://localhost';
const DISH_ID = '00000000-0000-0000-0002-000000000005'; // Poulet DG
const TABLE = Number(process.env.SMOKE_TABLE || 2);

async function api(path, { method = 'GET', body, token } = {}) {
  const headers = {};
  if (body) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = 'Bearer ' + token;
  const res = await fetch(BASE + path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  const text = await res.text();
  let data;
  try { data = JSON.parse(text); } catch { data = text; }
  if (!res.ok) throw new Error(`${method} ${path} -> ${res.status} ${text}`);
  return data;
}

function stompClient() {
  return new Promise((resolve, reject) => {
    const ws = new WebSocket('ws://localhost/kds/websocket');
    const pending = [];
    let buffer = '';

    const send = (cmd, headers = {}, body = '') => {
      const head = Object.entries(headers).map(([k, v]) => `${k}:${v}`).join('\n');
      ws.send(`${cmd}\n${head}\n\n${body}\0`);
    };

    const dispatch = (frame) => {
      if (frame.command !== 'MESSAGE') return;
      const dest = frame.headers.destination;
      const idx = pending.findIndex((p) => p.dest === dest);
      if (idx >= 0) {
        const [p] = pending.splice(idx, 1);
        clearTimeout(p.timer);
        p.resolve(frame);
      }
    };

    ws.onerror = (e) => reject(new Error('WebSocket error: ' + (e.message || 'inconnue')));
    ws.onopen = () => send('CONNECT', { 'accept-version': '1.2', host: 'localhost', 'heart-beat': '0,0' });
    ws.onmessage = (ev) => {
      buffer += ev.data;
      let i;
      while ((i = buffer.indexOf('\0')) >= 0) {
        const raw = buffer.slice(0, i);
        buffer = buffer.slice(i + 1);
        const sep = raw.indexOf('\n\n');
        const head = sep >= 0 ? raw.slice(0, sep) : raw;
        const body = sep >= 0 ? raw.slice(sep + 2) : '';
        const lines = head.split('\n');
        const command = lines.shift();
        const headers = {};
        for (const line of lines) {
          const p = line.indexOf(':');
          if (p > 0) headers[line.slice(0, p)] = line.slice(p + 1);
        }
        if (command === 'CONNECTED') {
          resolve({
            subscribe: (id, dest) => send('SUBSCRIBE', { id, destination: dest }),
            waitFor: (dest, ms = 15000) => new Promise((res, rej) => {
              const timer = setTimeout(() => rej(new Error('timeout en attente de ' + dest)), ms);
              pending.push({ dest, resolve: res, timer });
            }),
            close: () => ws.close(),
          });
        } else {
          dispatch({ command, headers, body });
        }
      }
    };
  });
}

(async () => {
  const checks = [];
  const ok = (label, detail = '') => { checks.push({ label, detail }); console.log('OK  ' + label + (detail ? ' — ' + detail : '')); };

  const health = await api('/api/health');
  ok('santé backend', health.status || JSON.stringify(health));

  // 1) Synchronisation hors-ligne du menu
  const fullSync = await api('/api/menu/sync');
  if (!fullSync.categories?.length || !fullSync.dishes?.length) throw new Error('sync complet vide');
  if (!fullSync.dishes.every((d) => d.published)) throw new Error('plat non publié dans la sync client');
  ok('sync complet', `${fullSync.categories.length} catégories, ${fullSync.dishes.length} plats, ${fullSync.options.length} options`);

  const delta = await api('/api/menu/sync?since=' + encodeURIComponent(fullSync.serverTime));
  if (delta.categories.length || delta.dishes.length || delta.options.length) {
    throw new Error('le delta devrait être vide sans modification');
  }
  ok('sync delta', 'aucun changement depuis serverTime');

  // 2) Idempotence : deux POST identiques avec le même clientRequestId
  const session = await api('/api/client/session/open', { method: 'POST', body: { tableNumber: TABLE } });
  ok('session client ouverte', `table ${TABLE}, session ${session.id}`);

  const clientRequestId = 'smoke-' + Date.now();
  const orderBody = {
    notes: 'Smoke test idempotence',
    items: [{ dishId: DISH_ID, optionIds: null, quantity: 1, notes: null }],
    clientRequestId,
  };
  const first = await api('/api/client/orders', { method: 'POST', body: orderBody, token: session.token });
  const second = await api('/api/client/orders', { method: 'POST', body: orderBody, token: session.token });
  if (first.id !== second.id) throw new Error(`doublon détecté : ${first.id} != ${second.id}`);
  ok('idempotence', `2 POST → même commande ${first.id}`);

  // 2) STOMP : abonnements staff + client
  const staff = await api('/api/auth/login', {
    method: 'POST',
    body: { email: 'serveur1@lesdelicesdupays.cm', password: 'Delices2026!' },
  });
  const serverId = staff.user.id;
  ok('login serveur', `user ${serverId}`);

  const stomp = await stompClient();
  stomp.subscribe('sub-staff', `/topic/staff/${serverId}`);
  stomp.subscribe('sub-client', `/topic/client/session/${session.id}`);

  // 3) Appel serveur → notification staff
  const staffMessage = stomp.waitFor(`/topic/staff/${serverId}`);
  const call = await api('/api/client/calls', { method: 'POST', token: session.token });
  const staffFrame = await staffMessage;
  if (!staffFrame.body.includes('CALL_RECEIVED')) throw new Error('notification staff inattendue : ' + staffFrame.body);
  ok('notification staff temps réel', staffFrame.body.slice(0, 120));

  // 4) Acquittement serveur → notification client
  const clientMessage = stomp.waitFor(`/topic/client/session/${session.id}`);
  await api(`/api/staff/calls/${call.id}/acknowledge`, { method: 'PATCH', token: staff.accessToken });
  const clientFrame = await clientMessage;
  if (!clientFrame.body.includes('CALL_ACKNOWLEDGED')) throw new Error('notification client inattendue : ' + clientFrame.body);
  ok('notification client temps réel', clientFrame.body.slice(0, 120));

  stomp.close();
  console.log(`\n${checks.length} vérifications réussies. clientRequestId=${clientRequestId} orderId=${first.id} sessionId=${session.id}`);
})().catch((e) => { console.error('ÉCHEC : ' + e.message); process.exit(1); });

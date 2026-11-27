// Smoke test de l'authentification STOMP (APP_SECURITY_ENABLED=true).
// Prérequis : stack Docker démarrée, base déjà peuplée par les fixtures.
// Usage : node scripts/smoke-stomp-auth.mjs

const BASE = 'http://localhost';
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

function stomp(token) {
  return new Promise((resolve, reject) => {
    const ws = new WebSocket('ws://localhost/kds/websocket');
    let buffer = '';
    let settled = false;
    let rejection = null;
    const messages = [];
    const waiters = [];
    const rejectionWaiters = [];

    const settle = (value) => { if (!settled) { settled = true; clearTimeout(connectTimer); resolve(value); } };

    const rejectNow = (reason) => {
      rejection = reason;
      while (rejectionWaiters.length) rejectionWaiters.shift()(reason);
    };

    const send = (cmd, headers = {}, body = '') => {
      const head = Object.entries(headers).map(([k, v]) => `${k}:${v}`).join('\n');
      ws.send(`${cmd}\n${head}\n\n${body}\0`);
    };

    const api = {
      connected: false,
      subscribe: (dest) => send('SUBSCRIBE', { id: 'sub-' + Math.random().toString(36).slice(2), destination: dest }),
      waitFor: (dest, ms = 8000) => new Promise((res, rej) => {
        const found = messages.find((m) => m.destination === dest);
        if (found) return res(found);
        const timer = setTimeout(() => rej(new Error('timeout en attente de ' + dest)), ms);
        waiters.push({ dest, resolve: res, timer });
      }),
      waitForRejection: (ms = 8000) => new Promise((res, rej) => {
        if (rejection) return res(rejection);
        const timer = setTimeout(() => rej(new Error('aucun refus reçu')), ms);
        rejectionWaiters.push((reason) => { clearTimeout(timer); res(reason); });
      }),
      close: () => ws.close(),
    };

    const connectTimer = setTimeout(() => {
      if (!settled) { settled = true; reject(new Error('timeout de connexion STOMP')); }
    }, 10000);

    ws.onopen = () => {
      const headers = { 'accept-version': '1.2', host: 'localhost', 'heart-beat': '0,0' };
      if (token) headers.Authorization = 'Bearer ' + token;
      send('CONNECT', headers);
    };

    ws.onclose = () => { rejectNow('connexion fermée'); };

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
          api.connected = true;
          settle(api);
        } else if (command === 'MESSAGE') {
          const frame = { destination: headers.destination, body };
          const idx = waiters.findIndex((w) => w.dest === headers.destination);
          if (idx >= 0) {
            const [w] = waiters.splice(idx, 1);
            clearTimeout(w.timer);
            w.resolve(frame);
          } else {
            messages.push(frame);
          }
        } else if (command === 'ERROR') {
          rejectNow('ERROR: ' + (headers.message || body));
          settle(api); // l'objet reste utilisable pour lire le refus
        }
      }
    };

    ws.onerror = () => { /* le refus arrive par ERROR ou close */ };
  });
}

(async () => {
  const ok = (label) => console.log('OK  ' + label);

  const session = await api('/api/client/session/open', { method: 'POST', body: { tableNumber: TABLE } });
  const staff = await api('/api/auth/login', {
    method: 'POST',
    body: { email: 'serveur1@lesdelicesdupays.cm', password: 'Delices2026!' },
  });
  const serverId = staff.user.id;

  // 1) Jeton JWT : abonnement à ses propres notifications accepté
  const staffWs = await stomp(staff.accessToken);
  staffWs.subscribe(`/topic/staff/${serverId}`);
  const staffMessage = staffWs.waitFor(`/topic/staff/${serverId}`);
  const call = await api('/api/client/calls', { method: 'POST', token: session.token });
  const received = await staffMessage;
  if (!received.body.includes('CALL_RECEIVED')) throw new Error('notification staff inattendue');
  ok('JWT valide : notifications personnelles reçues');
  staffWs.close();

  // 2) Jeton JWT : abonnement aux notifications d'un autre refusé
  const intruder = await stomp(staff.accessToken);
  intruder.subscribe(`/topic/staff/${crypto.randomUUID()}`);
  const staffDenied = await intruder.waitForRejection();
  ok("JWT valide : notifications d'un autre refusées (" + staffDenied + ')');
  intruder.close();

  // 3) Jeton de session : sa propre session acceptée
  const clientWs = await stomp(session.token);
  clientWs.subscribe(`/topic/client/session/${session.id}`);
  const clientMessage = clientWs.waitFor(`/topic/client/session/${session.id}`);
  await api(`/api/staff/calls/${call.id}/acknowledge`, { method: 'PATCH', token: staff.accessToken });
  const clientReceived = await clientMessage;
  if (!clientReceived.body.includes('CALL_ACKNOWLEDGED')) throw new Error('notification client inattendue');
  ok('Jeton client : notifications de sa session reçues');
  clientWs.close();

  // 4) Jeton de session : session d'un autre refusée
  const clientIntruder = await stomp(session.token);
  clientIntruder.subscribe(`/topic/client/session/${crypto.randomUUID()}`);
  const clientDenied = await clientIntruder.waitForRejection();
  ok("Jeton client : session d'un autre refusée (" + clientDenied + ')');
  clientIntruder.close();

  // 5) Sans jeton : CONNECT refusé
  const anonymous = await stomp(null);
  if (anonymous.connected) throw new Error('une connexion sans jeton a été acceptée');
  const reason = await anonymous.waitForRejection();
  ok('Sans jeton : connexion refusée (' + reason + ')');
  anonymous.close();

  console.log('\n5 vérifications de sécurité STOMP réussies.');
})().catch((e) => { console.error('ÉCHEC : ' + e.message); process.exit(1); });

// Test de charge DDP-47 : crée N commandes client et vérifie qu'aucune n'est perdue.
// Usage :
//   node scripts/load-test-orders.mjs                      → 20 commandes, sans pause
//   node scripts/load-test-orders.mjs --interval=6000      → 20 commandes en ~2 minutes (critère CDC)
//   node scripts/load-test-orders.mjs --count=50 --tables=1,2,3

const BASE = 'http://localhost';
const DISH_ID = '00000000-0000-0000-0002-000000000005'; // Poulet DG

const args = Object.fromEntries(process.argv.slice(2).map((arg) => {
  const [key, value = 'true'] = arg.replace(/^--/, '').split('=');
  return [key, value];
}));
const count = Number(args.count || 20);
const intervalMs = Number(args.interval || 0);
const tables = String(args.tables || '1,2,3').split(',').map(Number);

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

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

function percentile(values, p) {
  const sorted = [...values].sort((a, b) => a - b);
  const index = Math.min(sorted.length - 1, Math.ceil((p / 100) * sorted.length) - 1);
  return sorted[index];
}

(async () => {
  const runId = 'load-' + Date.now();
  const durations = [];
  const created = [];
  const startedAt = Date.now();

  for (let i = 0; i < count; i += 1) {
    const tableNumber = tables[i % tables.length];
    const session = await api('/api/client/session/open', { method: 'POST', body: { tableNumber } });
    const clientRequestId = `${runId}-${i}`;

    const t0 = performance.now();
    const order = await api('/api/client/orders', {
      method: 'POST',
      token: session.token,
      body: {
        notes: `Charge ${runId}`,
        items: [{ dishId: DISH_ID, optionIds: null, quantity: 1, notes: null }],
        clientRequestId,
      },
    });
    durations.push(performance.now() - t0);

    // Vérifie que la commande est bien relisible par son propre client (persistance réelle).
    const check = await api(`/api/client/orders/${order.id}`, { token: session.token });
    if (check.id !== order.id) throw new Error(`commande ${order.id} illisible`);
    created.push(order.id);

    process.stdout.write(`\r${i + 1}/${count} commandes créées`);
    if (intervalMs > 0 && i < count - 1) await sleep(intervalMs);
  }

  const totalMs = Date.now() - startedAt;
  const unique = new Set(created);
  console.log(`\n\n${count} commandes créées en ${(totalMs / 1000).toFixed(1)} s`);
  console.log(`Latence POST : p50 ${percentile(durations, 50).toFixed(0)} ms | p95 ${percentile(durations, 95).toFixed(0)} ms | max ${Math.max(...durations).toFixed(0)} ms`);
  console.log(`Identifiants uniques : ${unique.size}/${count}`);

  if (unique.size !== count) throw new Error('des commandes ont été dupliquées ou perdues');
  if (percentile(durations, 95) > 1000) throw new Error('p95 supérieur à 1 s');

  console.log(`\nSUCCÈS : ${count}/${count} commandes persistées, aucune perte, p95 < 1 s.`);
  console.log(`runId=${runId} (utilisable pour vérifier en base : clientRequestId ^= "${runId}-")`);
})().catch((e) => { console.error('\nÉCHEC : ' + e.message); process.exit(1); });

// Node 24, built-in HTTP and SQLite only. Run one instance per database.
import { createServer } from 'node:http';
import { DatabaseSync } from 'node:sqlite';
import { readFileSync } from 'node:fs';
import { createHash } from 'node:crypto';

const catalog = JSON.parse(readFileSync(new URL('../app/src/main/assets/catalog.json', import.meta.url)));
const dashboard = readFileSync(new URL('index.html', import.meta.url));
const uuid = /^[a-f\d]{8}-(?:[a-f\d]{4}-){3}[a-f\d]{12}$/i;

function validText(value, min, max) {
  return typeof value === 'string' && value.trim().length >= min && value.length <= max;
}

// Never rely on prices, tracking info or a total supplied by the phone.
function priceOrder({ id, address: a, lines: requested, total }) {
  if (!a || !validText(a.label, 1, 24) || !validText(a.recipient, 2, 64) ||
      !validText(a.street, 5, 160) || !validText(a.city, 2, 60) ||
      typeof a.pin !== 'string' || !/^[1-9]\d{5}$/.test(a.pin) ||
      typeof a.phone !== 'string' || !/^[6-9]\d{9}$/.test(a.phone)) return;
  if (!Array.isArray(requested) || !requested.length || requested.length > catalog.length) return;
  const lines = [];
  const seen = new Set();
  let sum = 0;
  for (const line of requested) {
    const product = catalog.find(item => item.id === line?.product?.id);
    if (!product || seen.has(product.id) || line.product.price !== product.price) return;
    const { quantity } = line;
    if (!Number.isInteger(quantity) || quantity < 1 || quantity > 20) return;
    seen.add(product.id);
    lines.push({ product, quantity, stage: 0 });
    sum += product.price * quantity;
  }
  if (sum !== total) return;
  const { label, recipient, street, city, pin, phone } = a;
  return { id, created: Date.now(), address: { label, recipient, street, city, pin, phone }, lines, total: sum };
}

async function readBody(req) {
  let size = 0;
  const chunks = [];
  for await (const chunk of req) {
    size += chunk.length;
    if (size > 32768) throw new Error('too large');
    chunks.push(chunk);
  }
  return JSON.parse(Buffer.concat(chunks).toString());
}

export function createStore(database, adminKey) {
  if (!adminKey || adminKey.length < 20) throw new Error('Set ADMIN_KEY to a private string of at least 20 characters.');
  const db = new DatabaseSync(database);
  db.exec('CREATE TABLE IF NOT EXISTS orders(id TEXT PRIMARY KEY, owner TEXT NOT NULL, receipt TEXT NOT NULL); CREATE INDEX IF NOT EXISTS customer ON orders(owner)');
  const streams = new Map();

  function snapshot(owner) {
    const rows = db.prepare('SELECT receipt FROM orders WHERE owner=? ORDER BY rowid DESC').all(owner);
    return 'data: ' + JSON.stringify({ catalog, orders: rows.map(row => JSON.parse(row.receipt)) }) + '\n\n';
  }

  function notify(owner) {
    const event = snapshot(owner);
    for (const [res, key] of streams) {
      if (owner === key) res.write(event);
    }
  }

  const server = createServer(async (req, res) => {
    res.setHeader('Cache-Control', 'no-store');
    res.setHeader('X-Content-Type-Options', 'nosniff');
    const reply = (code, object = {}) => {
      res.writeHead(code, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify(object));
    };
    try {
      const route = req.method + ' ' + req.url;
      if (route === 'GET /') {
        res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
        return res.end(dashboard);
      }
      const auth = req.headers.authorization;
      if (req.url.startsWith('/admin/')) {
        if (auth !== 'Bearer ' + adminKey) return reply(403);
        if (route === 'GET /admin/orders') {
          const rows = db.prepare('SELECT receipt FROM orders ORDER BY rowid DESC').all();
          return reply(200, rows.map(row => JSON.parse(row.receipt)));
        }
        if (route === 'POST /admin/advance') {
          const request = await readBody(req);
          if (!uuid.test(request?.id)) return reply(422);
          const row = db.prepare('SELECT owner,receipt FROM orders WHERE id=?').get(request.id);
          if (!row) return reply(404);
          const order = JSON.parse(row.receipt);
          const line = order.lines.find(l => l.product.id === request.product);
          // Reject stale clicks from a second staff browser.
          if (!line || line.stage !== request.stage || line.stage >= 3) return reply(409);
          line.stage++;
          db.prepare('UPDATE orders SET receipt=? WHERE id=?').run(JSON.stringify(order), order.id);
          notify(row.owner);
          return reply(200, order);
        }
        return reply(404);
      }
      if (!auth?.startsWith('Bearer ') || !uuid.test(auth.slice(7))) return reply(401);
      const owner = createHash('sha256').update(auth).digest('hex');
      if (route === 'GET /events') {
        res.writeHead(200, { 'Content-Type': 'text/event-stream', 'X-Accel-Buffering': 'no' });
        res.write(snapshot(owner));
        streams.set(res, owner);
        res.on('close', () => streams.delete(res));
        return;
      }
      if (route === 'POST /orders') {
        const input = await readBody(req);
        if (typeof input?.id !== 'string' || !uuid.test(input.id)) return reply(422);
        const existing = db.prepare('SELECT receipt,owner FROM orders WHERE id=?').get(input.id);
        if (existing) return existing.owner === owner ? reply(200, JSON.parse(existing.receipt)) : reply(422);
        const order = priceOrder(input);
        if (!order) return reply(422);
        db.prepare('INSERT INTO orders VALUES(?,?,?)').run(order.id, owner, JSON.stringify(order));
        reply(201, order);
        notify(owner);
        return;
      }
      reply(404);
    } catch (error) {
      if (res.headersSent) return res.destroy();
      reply(error instanceof SyntaxError || error.message === 'too large' ? 400 : 500);
    }
  });

  const keepAlive = setInterval(() => {
    for (const res of streams.keys()) res.write(': heartbeat\n\n');
  }, 15000);
  server.on('close', () => {
    clearInterval(keepAlive);
    db.close();
  });
  return server;
}

if (import.meta.main) {
  const port = Number(process.env.PORT || 3100);
  createStore(process.env.DB_FILE || 'server/store.sqlite', process.env.ADMIN_KEY)
    .listen(port, process.env.HOST || '127.0.0.1', () => console.log('Zest staff dashboard on port', port));
}

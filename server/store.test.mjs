import test from 'node:test';
import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';
import { once } from 'node:events';
import { createStore } from './store.mjs';

test('cash order, staff actions, live stream, access control and safe retries', {timeout:10000}, async t => {
  const admin = randomUUID(), customer = randomUUID(), other = randomUUID();
  const server = createStore(':memory:', admin);
  server.listen(0, '127.0.0.1');
  await once(server, 'listening');
  t.after(() => { server.closeAllConnections(); server.close(); });
  const base = 'http://127.0.0.1:' + server.address().port;
  const call = (path, key, body) => fetch(base + path, {
    method:body ? 'POST' : 'GET', headers:{Authorization:'Bearer ' + key}, body:JSON.stringify(body)
  });
  const stream = async key => {
    const res = await call('/events', key);
    const reader = res.body.pipeThrough(new TextDecoderStream()).getReader();
    let buffer = '';
    return async () => {
      while (!buffer.includes('\n\n')) buffer += (await reader.read()).value;
      const end = buffer.indexOf('\n\n');
      const payload = JSON.parse(buffer.slice(6, end));
      buffer = buffer.slice(end + 2);
      return payload;
    };
  };
  assert.equal((await call('/events', 'invalid')).status, 401);
  assert.equal((await call('/admin/orders', customer)).status, 403);
  const next = await stream(customer);
  const {catalog, orders} = await next();
  assert.equal(orders.length, 0);
  const order = {
    id:randomUUID(), address:{label:'Home', recipient:'Test User', street:'12 Test Road', city:'Pune',
      phone:'9000000000', pin:'411001'},
    lines:catalog.slice(0,2).map(product => ({product, quantity:1, stage:3})),
    total:catalog[0].price + catalog[1].price
  };
  for (const change of [{lines:[]}, {total:1}, {address:{}}, {lines:[order.lines[0], order.lines[0]]},
      {lines:[{product:catalog[0],quantity:-1}]}, {lines:[{product:{...catalog[0],price:1},quantity:1}]}]) {
    assert.equal((await call('/orders', customer, {...order, ...change})).status, 422);
  }
  assert.equal((await call('/orders', customer, order)).status, 201);
  assert.deepEqual((await next()).orders[0].lines.map(line => line.stage), [0,0]);
  assert.equal((await call('/orders', customer, order)).status, 200);
  assert.equal((await call('/orders', other, order)).status, 422);
  assert.equal((await (await stream(other))()).orders.length, 0);
  assert.equal((await (await call('/admin/orders', admin)).json()).length, 1);
  const advance = {id:order.id, product:catalog[0].id, stage:0};
  assert.equal((await call('/admin/advance', customer, advance)).status, 403);
  for (let stage = 0; stage < 3; stage++) {
    const input = {...advance, stage};
    assert.equal((await call('/admin/advance', admin, input)).status, 200);
    assert.equal((await call('/admin/advance', admin, input)).status, 409);
    assert.deepEqual((await next()).orders[0].lines.map(line => line.stage), [stage + 1,0]);
  }
  assert.equal((await (await stream(customer))()).orders[0].lines[0].stage, 3);
});

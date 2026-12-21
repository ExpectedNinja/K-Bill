const test = require('node:test');
const assert = require('node:assert/strict');
const { createApp } = require('../src/server');
const { RBAC_KEYS } = require('../src/rbac');

let server;
let baseUrl;
let db;

test.before(async () => {
  const created = createApp(':memory:');
  db = created.db;
  await new Promise(resolve => {
    server = created.app.listen(0, '127.0.0.1', () => {
      const addr = server.address();
      baseUrl = `http://127.0.0.1:${addr.port}`;
      resolve();
    });
  });
});

test.after(async () => {
  await new Promise(resolve => server.close(resolve));
  db.close();
});

test('health endpoint returns ok', async () => {
  const res = await fetch(`${baseUrl}/api/health`);
  assert.equal(res.status, 200);
  const body = await res.json();
  assert.equal(body.status, 'ok');
});

test('unauthenticated requests return 401', async () => {
  const res = await fetch(`${baseUrl}/api/sync/pull`);
  assert.equal(res.status, 401);
});

test('register owner, login, push & pull delta sync, and collection agent RBAC', async () => {
  // 1. Register owner
  const regRes = await fetch(`${baseUrl}/api/auth/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      email: 'owner@kbill.local',
      password: 'Password123!',
      business_name: 'K-Bill Cable Network',
      business_type: 'cable'
    })
  });
  assert.equal(regRes.status, 201);
  const regBody = await regRes.json();
  assert.ok(regBody.token);
  assert.equal(regBody.user.role_name, 'owner');
  assert.equal(Object.keys(regBody.user.rbac).length, 18);

  const ownerToken = regBody.token;

  // 2. Push customer + product + payment
  const pushRes = await fetch(`${baseUrl}/api/sync/push`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${ownerToken}`
    },
    body: JSON.stringify({
      changes: [
        {
          table_name: 'customer',
          record_uuid: 'cust-1',
          is_new: true,
          data: { full_name: 'Ramesh Sharma', mobile1: '9876543210', balance_amount: 500 }
        },
        {
          table_name: 'product',
          record_uuid: 'prod-1',
          is_new: true,
          data: { product_name: 'HD Pack', active_yn: 1 }
        },
        {
          table_name: 'payment',
          record_uuid: 'pay-1',
          is_new: true,
          data: { customer_id: 'cust-1', paid_amount: 200, mode: 1 }
        }
      ]
    })
  });
  assert.equal(pushRes.status, 200);
  const pushBody = await pushRes.json();
  assert.equal(pushBody.synced, 3);
  assert.equal(pushBody.server_version, 3);

  // 3. Create Collection Agent with KEY_COLLECT_PAYMEMT = false
  const agentRes = await fetch(`${baseUrl}/api/agents`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${ownerToken}`
    },
    body: JSON.stringify({
      phone: '9000000001',
      password: 'AgentPass1!',
      agent_name: 'Suresh Collector',
      rbac: { KEY_COLLECT_PAYMEMT: false, add_customer: true }
    })
  });
  assert.equal(agentRes.status, 201);
  const agentBody = await agentRes.json();
  const agentId = agentBody.agent.id;
  assert.equal(agentBody.agent.rbac.KEY_COLLECT_PAYMEMT, false);

  // 4. Login as Collection Agent
  const loginRes = await fetch(`${baseUrl}/api/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ identifier: '9000000001', password: 'AgentPass1!' })
  });
  assert.equal(loginRes.status, 200);
  const agentToken = (await loginRes.json()).token;

  // 5. Agent pulls owner's records
  const pullRes = await fetch(`${baseUrl}/api/sync/pull?since_version=0`, {
    headers: { Authorization: `Bearer ${agentToken}` }
  });
  assert.equal(pullRes.status, 200);
  const pullBody = await pullRes.json();
  assert.equal(pullBody.records.length, 3);
  assert.equal(pullBody.server_version, 3);

  // 6. Agent tries to push payment without KEY_COLLECT_PAYMEMT -> 403
  const deniedRes = await fetch(`${baseUrl}/api/sync/push`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${agentToken}`
    },
    body: JSON.stringify({
      changes: [
        { table_name: 'payment', record_uuid: 'pay-2', is_new: true, data: { paid_amount: 100 } }
      ]
    })
  });
  assert.equal(deniedRes.status, 403);

  // 7. Owner grants KEY_COLLECT_PAYMEMT to agent
  const permRes = await fetch(`${baseUrl}/api/agents/${agentId}/permissions`, {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${ownerToken}`
    },
    body: JSON.stringify({ KEY_COLLECT_PAYMEMT: true })
  });
  assert.equal(permRes.status, 200);
  const permBody = await permRes.json();
  assert.equal(permBody.rbac.KEY_COLLECT_PAYMEMT, true);
  assert.equal(Object.keys(permBody.rbac).length, RBAC_KEYS.length);

  // 8. Agent now pushes payment successfully
  const allowRes = await fetch(`${baseUrl}/api/sync/push`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${agentToken}`
    },
    body: JSON.stringify({
      changes: [
        { table_name: 'payment', record_uuid: 'pay-2', is_new: true, data: { paid_amount: 100 } }
      ]
    })
  });
  assert.equal(allowRes.status, 200);
  const allowBody = await allowRes.json();
  assert.equal(allowBody.synced, 1);
  assert.equal(allowBody.server_version, 4);

  // 9. Delta pull from version 3 returns only pay-2
  const deltaRes = await fetch(`${baseUrl}/api/sync/pull?since_version=3`, {
    headers: { Authorization: `Bearer ${ownerToken}` }
  });
  const deltaBody = await deltaRes.json();
  assert.equal(deltaBody.records.length, 1);
  assert.equal(deltaBody.records[0].record_uuid, 'pay-2');
});

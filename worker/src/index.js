import { neon } from '@neondatabase/serverless';

const RBAC_KEYS = [
  'update_sub',
  'add_customer',
  'delete_customer',
  'edit_customer',
  'edit_billing',
  'customer_status',
  'can_generate_bill',
  'KEY_CAN_CHANGE_PAYMENT_DATE',
  'change_billing_dates',
  'can_edit_bill',
  'can_adjust_balance',
  'can_delete_bill_or_payment',
  'KEY_ADD_PRODUCT',
  'KEY_DELETE_PRODUCT',
  'KEY_EDIT_PRODUCT_RATE',
  'KEY_COLLECT_PAYMEMT',
  'KEY_EDIT_PRODUCT_DETAILS',
  'KEY_SHOW_MONTHLY_COLLECTION'
];

const ALLOWED_TABLES = new Set([
  'product',
  'product_rate',
  'customer',
  'subscription',
  'payment',
  'payment_backup',
  'shop_balance',
  'sync_log',
  'hardware_detail',
  'expense',
  'complaint'
]);

let schemaInitialized = false;

function ownerPermissions() {
  const perms = {};
  for (const k of RBAC_KEYS) perms[k] = true;
  return perms;
}

function defaultAgentPermissions(overrides = {}) {
  const perms = {
    update_sub: false,
    add_customer: true,
    delete_customer: false,
    edit_customer: true,
    edit_billing: false,
    customer_status: false,
    can_generate_bill: true,
    KEY_CAN_CHANGE_PAYMENT_DATE: false,
    change_billing_dates: false,
    can_edit_bill: false,
    can_adjust_balance: false,
    can_delete_bill_or_payment: false,
    KEY_ADD_PRODUCT: false,
    KEY_DELETE_PRODUCT: false,
    KEY_EDIT_PRODUCT_RATE: false,
    KEY_COLLECT_PAYMEMT: true,
    KEY_EDIT_PRODUCT_DETAILS: false,
    KEY_SHOW_MONTHLY_COLLECTION: true
  };
  for (const k of RBAC_KEYS) {
    if (typeof overrides[k] === 'boolean') perms[k] = overrides[k];
  }
  return perms;
}

const CORS_HEADERS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Methods': 'GET, POST, PUT, OPTIONS',
  'Access-Control-Allow-Headers': 'Content-Type, Authorization'
};

function jsonResponse(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { 'Content-Type': 'application/json', ...CORS_HEADERS }
  });
}

function toHex(bytes) {
  return Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('');
}

function fromHex(hex) {
  const out = new Uint8Array(hex.length / 2);
  for (let i = 0; i < out.length; i++) {
    out[i] = parseInt(hex.slice(i * 2, i * 2 + 2), 16);
  }
  return out;
}

function b64UrlEncode(input) {
  const bytes = typeof input === 'string' ? new TextEncoder().encode(input) : input;
  let str = '';
  for (let i = 0; i < bytes.length; i++) str += String.fromCharCode(bytes[i]);
  return btoa(str).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/g, '');
}

function b64UrlDecode(b64u) {
  const b64 = b64u.replace(/-/g, '+').replace(/_/g, '/') + '==='.slice((b64u.length + 3) % 4);
  const bin = atob(b64);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

async function hashPassword(password) {
  const salt = crypto.getRandomValues(new Uint8Array(16));
  const key = await crypto.subtle.importKey(
    'raw',
    new TextEncoder().encode(password),
    { name: 'PBKDF2' },
    false,
    ['deriveBits']
  );
  const bits = await crypto.subtle.deriveBits(
    { name: 'PBKDF2', salt, iterations: 100000, hash: 'SHA-256' },
    key,
    256
  );
  return `pbkdf2$${toHex(salt)}$${toHex(new Uint8Array(bits))}`;
}

async function verifyPassword(password, stored) {
  const parts = String(stored || '').split('$');
  if (parts.length !== 3 || parts[0] !== 'pbkdf2') return false;
  const salt = fromHex(parts[1]);
  const expected = parts[2];
  const key = await crypto.subtle.importKey(
    'raw',
    new TextEncoder().encode(password),
    { name: 'PBKDF2' },
    false,
    ['deriveBits']
  );
  const bits = await crypto.subtle.deriveBits(
    { name: 'PBKDF2', salt, iterations: 100000, hash: 'SHA-256' },
    key,
    256
  );
  const actual = toHex(new Uint8Array(bits));
  if (actual.length !== expected.length) return false;
  let diff = 0;
  for (let i = 0; i < actual.length; i++) diff |= actual.charCodeAt(i) ^ expected.charCodeAt(i);
  return diff === 0;
}

async function signJwt(payload, secret) {
  const header = b64UrlEncode(JSON.stringify({ alg: 'HS256', typ: 'JWT' }));
  const now = Math.floor(Date.now() / 1000);
  const body = b64UrlEncode(JSON.stringify({ ...payload, iat: now, exp: now + 30 * 86400 }));
  const signingInput = `${header}.${body}`;
  const key = await crypto.subtle.importKey(
    'raw',
    new TextEncoder().encode(secret),
    { name: 'HMAC', hash: 'SHA-256' },
    false,
    ['sign']
  );
  const sig = new Uint8Array(
    await crypto.subtle.sign('HMAC', key, new TextEncoder().encode(signingInput))
  );
  return `${signingInput}.${b64UrlEncode(sig)}`;
}

async function verifyJwt(token, secret) {
  const parts = token.split('.');
  if (parts.length !== 3) return null;
  const [header, body, sig] = parts;
  const key = await crypto.subtle.importKey(
    'raw',
    new TextEncoder().encode(secret),
    { name: 'HMAC', hash: 'SHA-256' },
    false,
    ['verify']
  );
  const valid = await crypto.subtle.verify(
    'HMAC',
    key,
    b64UrlDecode(sig),
    new TextEncoder().encode(`${header}.${body}`)
  );
  if (!valid) return null;
  const payload = JSON.parse(new TextDecoder().decode(b64UrlDecode(body)));
  if (payload.exp && Math.floor(Date.now() / 1000) > payload.exp) return null;
  return payload;
}

async function ensureSchema(sql) {
  if (schemaInitialized) return;
  await sql`
    CREATE TABLE IF NOT EXISTS users (
      id BIGSERIAL PRIMARY KEY,
      email TEXT UNIQUE,
      phone TEXT UNIQUE,
      password_hash TEXT NOT NULL,
      business_name TEXT NOT NULL,
      business_type TEXT NOT NULL DEFAULT 'cable',
      role_name TEXT NOT NULL DEFAULT 'owner',
      parent_user_id BIGINT REFERENCES users(id) ON DELETE CASCADE,
      rbac_json TEXT NOT NULL,
      created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
      updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
    )
  `;
  await sql`
    CREATE TABLE IF NOT EXISTS sync_records (
      id BIGSERIAL PRIMARY KEY,
      owner_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
      table_name TEXT NOT NULL,
      record_uuid TEXT NOT NULL,
      data_json TEXT NOT NULL,
      version BIGINT NOT NULL,
      upd_timestamp TIMESTAMPTZ NOT NULL DEFAULT NOW(),
      deleted_yn INTEGER NOT NULL DEFAULT 0,
      UNIQUE(owner_id, table_name, record_uuid)
    )
  `;
  await sql`
    CREATE INDEX IF NOT EXISTS idx_sync_owner_ver
    ON sync_records(owner_id, version)
  `;
  schemaInitialized = true;
}

function checkAgentRbac(user, change) {
  if (user.role_name === 'owner') return null;
  const rbac = user.rbac || {};
  const t = change.table_name;
  const isDelete = Number(change.deleted_yn) === 1;
  const isNew = Boolean(change.is_new);

  if (t === 'customer') {
    if (isDelete && !rbac.delete_customer) return 'delete_customer permission required';
    if (isNew && !rbac.add_customer) return 'add_customer permission required';
    if (!isNew && !isDelete && !rbac.edit_customer) return 'edit_customer permission required';
  } else if (t === 'payment' || t === 'shop_balance') {
    if (isDelete && !rbac.can_delete_bill_or_payment) return 'can_delete_bill_or_payment permission required';
    if (!isDelete && !rbac.KEY_COLLECT_PAYMEMT) return 'KEY_COLLECT_PAYMEMT permission required';
  } else if (t === 'product') {
    if (isDelete && !rbac.KEY_DELETE_PRODUCT) return 'KEY_DELETE_PRODUCT permission required';
    if (isNew && !rbac.KEY_ADD_PRODUCT) return 'KEY_ADD_PRODUCT permission required';
    if (!isNew && !isDelete && !rbac.KEY_EDIT_PRODUCT_DETAILS) return 'KEY_EDIT_PRODUCT_DETAILS permission required';
  } else if (t === 'product_rate') {
    if (!rbac.KEY_EDIT_PRODUCT_RATE) return 'KEY_EDIT_PRODUCT_RATE permission required';
  } else if (t === 'subscription') {
    if (!rbac.update_sub) return 'update_sub permission required';
  }
  return null;
}

async function authenticate(request, sql, jwtSecret) {
  const hdr = request.headers.get('Authorization') || '';
  const token = hdr.startsWith('Bearer ') ? hdr.slice(7).trim() : null;
  if (!token) return null;
  const payload = await verifyJwt(token, jwtSecret);
  if (!payload || !payload.sub) return null;
  const rows = await sql`
    SELECT id, email, phone, business_name, business_type, role_name, parent_user_id, rbac_json
    FROM users WHERE id = ${Number(payload.sub)}
  `;
  if (!rows.length) return null;
  const user = rows[0];
  return {
    id: Number(user.id),
    email: user.email,
    phone: user.phone,
    business_name: user.business_name,
    business_type: user.business_type,
    role_name: user.role_name,
    parent_user_id: user.parent_user_id ? Number(user.parent_user_id) : null,
    owner_id: Number(user.parent_user_id || user.id),
    rbac: JSON.parse(user.rbac_json)
  };
}

export default {
  async fetch(request, env) {
    if (request.method === 'OPTIONS') {
      return new Response(null, { status: 204, headers: CORS_HEADERS });
    }

    const url = new URL(request.url);
    const path = url.pathname;

    if (path === '/api/health' && request.method === 'GET') {
      return jsonResponse({
        status: 'ok',
        service: 'k-bill-sync',
        db: 'neon-postgres',
        configured: Boolean(env.DATABASE_URL)
      });
    }

    if (!env.DATABASE_URL) {
      return jsonResponse({ error: 'DATABASE_URL secret is not configured on Worker' }, 500);
    }

    const jwtSecret = env.KBILL_JWT_SECRET || 'kbill-dev-secret-change-in-prod';
    const sql = neon(env.DATABASE_URL);

    try {
      await ensureSchema(sql);

      if (path === '/api/auth/register' && request.method === 'POST') {
        const { email, phone, password, business_name, business_type } = await request.json();
        if (!password || (!email && !phone) || !business_name) {
          return jsonResponse({ error: 'business_name, password, and email or phone are required' }, 400);
        }
        const existing = email
          ? await sql`SELECT id FROM users WHERE email = ${email}`
          : await sql`SELECT id FROM users WHERE phone = ${phone}`;
        if (existing.length > 0) {
          return jsonResponse({ error: 'Account already exists' }, 409);
        }
        const hash = await hashPassword(password);
        const rbacJson = JSON.stringify(ownerPermissions());
        const inserted = await sql`
          INSERT INTO users (email, phone, password_hash, business_name, business_type, role_name, parent_user_id, rbac_json)
          VALUES (${email || null}, ${phone || null}, ${hash}, ${business_name}, ${business_type || 'cable'}, 'owner', NULL, ${rbacJson})
          RETURNING id, email, phone, business_name, business_type, role_name, parent_user_id, rbac_json
        `;
        const u = inserted[0];
        const user = { ...u, id: Number(u.id), owner_id: Number(u.id), rbac: JSON.parse(u.rbac_json) };
        const token = await signJwt({ sub: user.id, role_name: user.role_name, owner_id: user.owner_id }, jwtSecret);
        return jsonResponse({ token, user }, 201);
      }

      if (path === '/api/auth/login' && request.method === 'POST') {
        const { identifier, email, phone, password } = await request.json();
        const idVal = (identifier || email || phone || '').trim();
        if (!idVal || !password) {
          return jsonResponse({ error: 'identifier/email/phone and password are required' }, 400);
        }
        const rows = await sql`SELECT * FROM users WHERE email = ${idVal} OR phone = ${idVal}`;
        if (!rows.length || !(await verifyPassword(password, rows[0].password_hash))) {
          return jsonResponse({ error: 'Invalid credentials' }, 401);
        }
        const u = rows[0];
        const ownerId = Number(u.parent_user_id || u.id);
        const user = {
          id: Number(u.id),
          email: u.email,
          phone: u.phone,
          business_name: u.business_name,
          business_type: u.business_type,
          role_name: u.role_name,
          parent_user_id: u.parent_user_id ? Number(u.parent_user_id) : null,
          owner_id: ownerId,
          rbac: JSON.parse(u.rbac_json)
        };
        const token = await signJwt({ sub: user.id, role_name: user.role_name, owner_id: ownerId }, jwtSecret);
        return jsonResponse({ token, user });
      }

      const authUser = await authenticate(request, sql, jwtSecret);
      if (!authUser) {
        return jsonResponse({ error: 'Unauthorized' }, 401);
      }

      if (path === '/api/auth/me' && request.method === 'GET') {
        return jsonResponse({ user: authUser });
      }

      if (path === '/api/sync/push' && request.method === 'POST') {
        const body = await request.json();
        const changes = Array.isArray(body?.changes) ? body.changes : [];
        for (const c of changes) {
          if (!ALLOWED_TABLES.has(c.table_name) || !c.record_uuid) {
            return jsonResponse({ error: `Invalid change entry for table ${c.table_name}` }, 400);
          }
          const denied = checkAgentRbac(authUser, c);
          if (denied) return jsonResponse({ error: denied }, 403);
        }

        const maxRows = await sql`
          SELECT COALESCE(MAX(version), 0) AS max_ver FROM sync_records WHERE owner_id = ${authUser.owner_id}
        `;
        let nextVer = Number(maxRows[0].max_ver || 0);
        const now = new Date().toISOString();
        let synced = 0;

        for (const c of changes) {
          nextVer += 1;
          const dataStr = JSON.stringify(c.data || {});
          const updTs = c.upd_timestamp || now;
          const delYn = c.deleted_yn ? 1 : 0;
          await sql`
            INSERT INTO sync_records (owner_id, table_name, record_uuid, data_json, version, upd_timestamp, deleted_yn)
            VALUES (${authUser.owner_id}, ${c.table_name}, ${String(c.record_uuid)}, ${dataStr}, ${nextVer}, ${updTs}, ${delYn})
            ON CONFLICT (owner_id, table_name, record_uuid) DO UPDATE SET
              data_json = EXCLUDED.data_json,
              version = EXCLUDED.version,
              upd_timestamp = EXCLUDED.upd_timestamp,
              deleted_yn = EXCLUDED.deleted_yn
          `;
          synced += 1;
        }
        return jsonResponse({ synced, server_version: nextVer });
      }

      if (path === '/api/sync/pull' && request.method === 'GET') {
        const since = Number(url.searchParams.get('since_version') || 0);
        const rows = await sql`
          SELECT table_name, record_uuid, data_json, version, upd_timestamp, deleted_yn
          FROM sync_records
          WHERE owner_id = ${authUser.owner_id} AND version > ${since}
          ORDER BY version ASC
        `;
        const maxRows = await sql`
          SELECT COALESCE(MAX(version), 0) AS max_ver FROM sync_records WHERE owner_id = ${authUser.owner_id}
        `;
        const records = rows.map((r) => ({
          table_name: r.table_name,
          record_uuid: r.record_uuid,
          data: JSON.parse(r.data_json),
          version: Number(r.version),
          upd_timestamp: r.upd_timestamp,
          deleted_yn: Number(r.deleted_yn)
        }));
        return jsonResponse({ server_version: Number(maxRows[0].max_ver || 0), records });
      }

      if (path === '/api/agents' && request.method === 'GET') {
        if (authUser.role_name !== 'owner') return jsonResponse({ error: 'Owner access required' }, 403);
        const rows = await sql`
          SELECT id, email, phone, business_name, business_type, role_name, rbac_json, created_at
          FROM users WHERE parent_user_id = ${authUser.id}
        `;
        return jsonResponse({
          agents: rows.map((r) => ({ ...r, id: Number(r.id), rbac: JSON.parse(r.rbac_json) }))
        });
      }

      if (path === '/api/agents' && request.method === 'POST') {
        if (authUser.role_name !== 'owner') return jsonResponse({ error: 'Owner access required' }, 403);
        const { email, phone, password, agent_name, rbac } = await request.json();
        if (!password || (!email && !phone)) {
          return jsonResponse({ error: 'password and email or phone are required' }, 400);
        }
        const existing = email
          ? await sql`SELECT id FROM users WHERE email = ${email}`
          : await sql`SELECT id FROM users WHERE phone = ${phone}`;
        if (existing.length > 0) return jsonResponse({ error: 'Agent account already exists' }, 409);

        const hash = await hashPassword(password);
        const perms = JSON.stringify(defaultAgentPermissions(rbac || {}));
        const inserted = await sql`
          INSERT INTO users (email, phone, password_hash, business_name, business_type, role_name, parent_user_id, rbac_json)
          VALUES (${email || null}, ${phone || null}, ${hash}, ${agent_name || authUser.business_name}, ${authUser.business_type}, 'collection_agent', ${authUser.id}, ${perms})
          RETURNING id, email, phone, business_name, business_type, role_name, rbac_json, created_at
        `;
        const a = inserted[0];
        return jsonResponse({ agent: { ...a, id: Number(a.id), rbac: JSON.parse(a.rbac_json) } }, 201);
      }

      const agentPermMatch = path.match(/^\/api\/agents\/(\d+)\/permissions$/);
      if (agentPermMatch && request.method === 'PUT') {
        if (authUser.role_name !== 'owner') return jsonResponse({ error: 'Owner access required' }, 403);
        const agentId = Number(agentPermMatch[1]);
        const rows = await sql`SELECT * FROM users WHERE id = ${agentId} AND parent_user_id = ${authUser.id}`;
        if (!rows.length) return jsonResponse({ error: 'Agent not found' }, 404);
        const current = JSON.parse(rows[0].rbac_json);
        const body = await request.json();
        const updates = body?.rbac || body || {};
        for (const k of RBAC_KEYS) {
          if (typeof updates[k] === 'boolean') current[k] = updates[k];
        }
        await sql`
          UPDATE users SET rbac_json = ${JSON.stringify(current)}, updated_at = NOW() WHERE id = ${agentId}
        `;
        return jsonResponse({ id: agentId, rbac: current });
      }

      return jsonResponse({ error: 'Not found' }, 404);
    } catch (err) {
      console.error(JSON.stringify({ level: 'error', path, message: err?.message || String(err) }));
      return jsonResponse({ error: err?.message || 'Internal server error' }, 500);
    }
  }
};

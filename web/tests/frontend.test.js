const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const roles = require('../js/roles');
const { KBillDatabase, TABLES } = require('../js/db');
const { LANGUAGES, I18nEngine } = require('../js/i18n');
const { generateSvg, encodeMatrix, _internal: qrInternal } = require('../js/qr');
const { SyncClient } = require('../js/sync');
const { createApp } = require('../../backend/src/server');
const { DatabaseSync } = require('node:sqlite');

function createMockStorage() {
  const map = new Map();
  return {
    getItem: k => (map.has(k) ? map.get(k) : null),
    setItem: (k, v) => map.set(k, String(v))
  };
}

test('roles covers all 13 verticals, 5 archetypes, and 18 RBAC flags', () => {
  assert.equal(roles.BUSINESS_VERTICALS.length, 13);
  assert.equal(roles.RBAC_KEYS.length, 18);
  const archetypes = new Set(roles.BUSINESS_VERTICALS.map(v => v.archetype));
  assert.deepEqual(
    archetypes,
    new Set(['khata', 'subscription', 'daily', 'agent', 'newspaper_other'])
  );
  assert.equal(roles.can({ role_name: 'owner', rbac: {} }, 'delete_customer'), true);
  assert.equal(roles.can({ role_name: 'collection_agent', rbac: { delete_customer: false } }, 'delete_customer'), false);
  assert.equal(roles.can({ role_name: 'collection_agent', rbac: { KEY_COLLECT_PAYMEMT: true } }, 'KEY_COLLECT_PAYMEMT'), true);
});

test('db supports all 9 Bix42 tables, billing, khata, payments, CSV & JSON backup/restore', () => {
  assert.equal(TABLES.length, 9);
  const storage = createMockStorage();
  const db = new KBillDatabase({ storage });

  const cust = db.addCustomer({ full_name: 'Anita Verma', mobile1: '9988776655', balance_amount: 100 });
  const prod = db.addProduct({ product_name: 'Fiber 100Mbps', rate_amount: 499 });
  db.addSubscription(cust._id, prod._id, 1);
  db.addHardwareDetail({ customer_id: cust._id, stb_no: 'ONT-9988' });

  // Generate bill -> 100 + 499 = 599
  const bill = db.generateCustomerBill(cust._id);
  assert.equal(bill.bill_amount, 499);
  assert.equal(bill.new_balance, 599);

  // Payment with discount -> 599 - (500 + 99) = 0
  const pay = db.recordPayment({ customer_id: cust._id, paid_amount: 500, discount: 99, mode: 2 });
  assert.equal(pay.new_balance, 0);

  // Khata credit & debit
  const k1 = db.addKhataEntry({ customer_id: cust._id, amount: 250, type: 1, comment: 'Groceries' });
  assert.equal(k1.new_balance, 250);
  const k2 = db.addKhataEntry({ customer_id: cust._id, amount: 100, type: 2, comment: 'Cash' });
  assert.equal(k2.new_balance, 150);

  const metrics = db.getDashboardMetrics();
  assert.equal(metrics.active_customers, 1);
  assert.equal(metrics.total_receivable, 150);
  assert.equal(metrics.today_collection, 500);

  // CSV & JSON roundtrip
  const csv = db.exportCsv('customer');
  assert.ok(csv.includes('Anita Verma'));
  const backup = db.exportJson();

  const db2 = new KBillDatabase({ storage: createMockStorage() });
  db2.importJson(backup);
  assert.equal(db2.list('customer').length, 1);
  assert.equal(db2.list('hardware_detail').length, 1);
});

test('i18n loads all 9 language JSON files', async () => {
  assert.equal(LANGUAGES.length, 9);
  const engine = new I18nEngine();
  for (const l of LANGUAGES) {
    const dict = await engine.load(l.code, async code => {
      const raw = fs.readFileSync(path.join(__dirname, '..', 'i18n', `${code}.json`), 'utf8');
      return JSON.parse(raw);
    });
    assert.equal(dict.app_name, 'K-Bill');
    assert.ok(Object.keys(dict).length >= 80);
  }
});

test('qr generator outputs valid ISO/IEC 18004 matrix and SVG with quiet zone', () => {
  // Known ISO/IEC 18004 V1-M Reed-Solomon test vector
  const rs = qrInternal.rsEncode(
    Uint8Array.from([32, 91, 11, 120, 209, 114, 220, 77, 67, 64, 236, 17, 236, 17, 236, 17]),
    10
  );
  assert.deepEqual(Array.from(rs), [196, 35, 39, 119, 235, 215, 231, 226, 93, 23]);
  assert.equal(qrInternal.formatBits(0b00, 0), 0x5412);

  // V1 (21x21)
  const q1 = encodeMatrix('HI');
  assert.equal(q1.version, 1);
  assert.equal(q1.size, 21);

  // V2+ (25x25) for customer QR
  const q2 = encodeMatrix('KBILL:KB-0001:Test');
  assert.equal(q2.version, 2);
  assert.equal(q2.size, 25);

  // UPI payment URI
  const qUpi = encodeMatrix('upi://pay?pa=sharma@upi&pn=Sharma%20Cable&am=499.00&cu=INR');
  assert.ok(qUpi.version >= 4);
  assert.equal(qUpi.size, qUpi.version * 4 + 17);

  // Version >= 7 (tests version info placement + multi-block interleaving)
  const longPayload = 'KBILL:' + 'A'.repeat(130);
  const qLong = encodeMatrix(longPayload);
  assert.ok(qLong.version >= 7);

  // Version 10 Level L max capacity (271 bytes) and overflow
  const qV10L = encodeMatrix('B'.repeat(271), 'L');
  assert.equal(qV10L.version, 10);
  assert.equal(qV10L.ecLevel, 'L');
  assert.equal(qV10L.size, 57);
  assert.throws(() => encodeMatrix('B'.repeat(272), 'L'), /Version 10 capacity/);

  // UTF-8 multi-byte support
  const qUtf8 = encodeMatrix('KBILL:KB-0002:ग्राहक');
  assert.ok(qUtf8.size >= 21);

  // Structural checks on matrix: finder patterns, timing patterns, dark module, format copies
  for (const q of [q1, q2, qUpi, qLong]) {
    const n = q.size;
    const m = q.matrix;
    // Top-left, top-right, bottom-left 7x7 finder corners
    for (const [r0, c0] of [[0, 0], [0, n - 7], [n - 7, 0]]) {
      assert.equal(m[r0][c0], 1);
      assert.equal(m[r0 + 3][c0 + 3], 1);
      assert.equal(m[r0 + 1][c0 + 1], 0);
    }
    // Timing patterns on row 6 and col 6
    for (let i = 8; i < n - 8; i++) {
      assert.equal(m[6][i], i % 2 === 0 ? 1 : 0);
      assert.equal(m[i][6], i % 2 === 0 ? 1 : 0);
    }
    // Dark module at (n - 8, 8)
    assert.equal(m[n - 8][8], 1);
  }

  const svg = generateSvg('KBILL:KB-0001:Test', 120);
  assert.ok(svg.startsWith('<svg'));
  assert.ok(svg.includes('viewBox="0 0 33 33"')); // 25 + 4*2 quiet zone
  assert.ok(svg.includes('<rect'));
});

test('bottom navigation adapts to archetype and translates tab labels via i18n', async () => {
  function makeClassList(initial = []) {
    const set = new Set(initial);
    return {
      add: (...cls) => cls.forEach(c => set.add(c)),
      remove: (...cls) => cls.forEach(c => set.delete(c)),
      toggle: (c, force) => {
        if (force === undefined) {
          if (set.has(c)) { set.delete(c); return false; }
          set.add(c); return true;
        }
        if (force) set.add(c); else set.delete(c);
        return Boolean(force);
      },
      contains: c => set.has(c)
    };
  }
  function makeEl(tag, attrs = {}) {
    return {
      tagName: tag.toUpperCase(),
      dataset: { ...(attrs.dataset || {}) },
      classList: makeClassList(attrs.classes || []),
      textContent: attrs.textContent || '',
      value: attrs.value || '',
      checked: false,
      style: {},
      children: [],
      _innerHTML: '',
      set innerHTML(v) { this._innerHTML = String(v); },
      get innerHTML() { return this._innerHTML; },
      querySelectorAll(sel) {
        if (sel === '.nav-btn') return this.children;
        return [];
      },
      onclick: null
    };
  }

  const navBtns = [
    makeEl('button', { dataset: { tab: 'dashboard' }, classes: ['nav-btn', 'active'], textContent: 'Dashboard' }),
    makeEl('button', { dataset: { tab: 'customers' }, classes: ['nav-btn'], textContent: 'Customers' }),
    makeEl('button', { dataset: { tab: 'products' }, classes: ['nav-btn'], textContent: 'Products' }),
    makeEl('button', { dataset: { tab: 'reports' }, classes: ['nav-btn'], textContent: 'Reports' }),
    makeEl('button', { dataset: { tab: 'settings' }, classes: ['nav-btn'], textContent: 'Settings' })
  ];
  const navEl = makeEl('nav', { classes: ['bottom-nav'] });
  navEl.children = navBtns;

  const byId = new Map([
    ['app-main', makeEl('main')],
    ['modal-root', makeEl('div', { classes: ['modal-backdrop', 'hidden'] })],
    ['toast-root', makeEl('div', { classes: ['toast', 'hidden'] })],
    ['bottom-nav', navEl],
    ['hdr-business', makeEl('div')],
    ['hdr-vertical', makeEl('div')],
    ['btn-sync-now', makeEl('button')],
    ['btn-scan-qr', makeEl('button')]
  ]);

  const storage = createMockStorage();
  const db = new KBillDatabase({ storage });
  db.setMeta({ business_name: 'Cable Net', business_type: 'cable', language: 'hi', role_name: 'owner' });

  const hiDict = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'i18n', 'hi.json'), 'utf8'));
  const enDict = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'i18n', 'en.json'), 'utf8'));

  const ctx = {
    console,
    setTimeout,
    clearTimeout,
    fetch: async (url) => ({
      ok: true,
      json: async () => (url.includes('hi.json') ? hiDict : enDict)
    }),
    document: {
      getElementById: id => byId.get(id) || makeEl('div')
    },
    KBillRoles: roles,
    KBillDB: { KBillDatabase: function () { return db; } },
    KBillSync: { SyncClient },
    KBillBridge: { scanQrCode: async () => null },
    KBillQR: { generateSvg }
  };
  ctx.self = ctx;

  const i18nCode = fs.readFileSync(path.join(__dirname, '..', 'js', 'i18n.js'), 'utf8');
  const appCode = fs.readFileSync(path.join(__dirname, '..', 'js', 'app.js'), 'utf8');
  vm.runInNewContext(i18nCode, ctx);
  vm.runInNewContext(appCode, ctx);
  await new Promise(r => setTimeout(r, 30));

  // Cable owner: Products tab visible & Hindi labels applied
  const productsBtn = navBtns.find(b => b.dataset.tab === 'products');
  const customersBtn = navBtns.find(b => b.dataset.tab === 'customers');
  const reportsBtn = navBtns.find(b => b.dataset.tab === 'reports');
  const dashboardBtn = navBtns.find(b => b.dataset.tab === 'dashboard');

  assert.equal(productsBtn.classList.contains('hidden'), false);
  assert.equal(customersBtn.textContent, hiDict.customer);
  assert.equal(productsBtn.textContent, hiDict.product);
  assert.equal(reportsBtn.textContent, hiDict.reports);

  // Navigate to Products tab on cable
  productsBtn.onclick();
  assert.equal(productsBtn.classList.contains('active'), true);

  // Switch to shopkeeper (khata) -> Products tab hidden & redirected to dashboard
  db.setMeta({ business_type: 'shopkeeper' });
  dashboardBtn.onclick(); // triggers render; test direct redirect from products:
  db.setMeta({ business_type: 'cable' });
  productsBtn.onclick();
  assert.equal(productsBtn.classList.contains('active'), true);
  db.setMeta({ business_type: 'shopkeeper' });
  // Simulate settings save / re-render via logout or sync or nav
  // Re-run with shopkeeper while currentTab === 'products' by calling set-logout on settings
  byId.set('set-logout', makeEl('button'));
  byId.set('set-save-biz', makeEl('button'));
  byId.set('set-save-lock', makeEl('button'));
  byId.set('set-bname', makeEl('input', { value: 'Shop' }));
  byId.set('set-btype', makeEl('select', { value: 'shopkeeper' }));
  byId.set('set-lang', makeEl('select', { value: 'hi' }));
  // Re-evaluate with currentTab = 'products' then switch to collection_agent
  const settingsBtn = navBtns.find(b => b.dataset.tab === 'settings');
  settingsBtn.onclick();
  // Verify collection_agent hides products tab
  db.setMeta({ business_type: 'cable', role_name: 'collection_agent' });
  productsBtn.onclick();
  assert.equal(productsBtn.classList.contains('hidden'), true);
  assert.equal(dashboardBtn.classList.contains('active'), true);
});

test('frontend SyncClient integrates end-to-end with backend server', async () => {
  const { app, db: serverDb } = createApp(':memory:');
  const server = await new Promise(resolve => {
    const s = app.listen(0, '127.0.0.1', () => resolve(s));
  });
  const baseUrl = `http://127.0.0.1:${server.address().port}`;

  try {
    const localDb = new KBillDatabase({ storage: createMockStorage() });
    localDb.setMeta({ server_url: baseUrl, business_name: 'Sync Store', business_type: 'shopkeeper' });
    const client = new SyncClient(localDb);

    await client.register({
      email: 'sync@kbill.local',
      password: 'Password1!',
      business_name: 'Sync Store',
      business_type: 'shopkeeper'
    });

    localDb.addCustomer({ full_name: 'Local Customer', balance_amount: 300 });
    const res = await client.syncNow();
    assert.equal(res.pushed, 1);
    assert.equal(res.server_version, 1);

    // Second device pulls
    const device2Db = new KBillDatabase({ storage: createMockStorage() });
    device2Db.setMeta({ server_url: baseUrl });
    const client2 = new SyncClient(device2Db);
    await client2.login({ identifier: 'sync@kbill.local', password: 'Password1!' });
    const res2 = await client2.syncNow();
    assert.equal(res2.pulled, 1);
    assert.equal(device2Db.list('customer')[0].full_name, 'Local Customer');
  } finally {
    await new Promise(resolve => server.close(resolve));
    serverDb.close();
  }
});

test('native SQLite bridge preserves record_uuid/dirty_yn, handles update RBAC, deletes, and importJson', async () => {
  function createMockNativeSqlite() {
    const sqlite = new DatabaseSync(':memory:');
    sqlite.exec(`
      CREATE TABLE product (_id INTEGER PRIMARY KEY AUTOINCREMENT, server_pid INTEGER, record_uuid TEXT, dirty_yn INTEGER NOT NULL DEFAULT 1, product_name TEXT NOT NULL, hsn_code TEXT, product_desc TEXT, create_timestamp TEXT, upd_timestamp TEXT, addition_source INTEGER, delivery_charge_in_cur REAL, status_date TEXT, active_yn INTEGER NOT NULL DEFAULT 1, gst REAL, child_ids TEXT, genre TEXT, hd_sd TEXT, pay_fta TEXT, is_bouquet INTEGER, channel_price REAL, broadcaster TEXT, product_code TEXT, UNIQUE (product_name) ON CONFLICT IGNORE);
      CREATE TABLE product_rate (_id INTEGER PRIMARY KEY AUTOINCREMENT, record_uuid TEXT, dirty_yn INTEGER NOT NULL DEFAULT 1, product_id INTEGER, frequency_id INTEGER, product_bill_type_id INTEGER, rate_amount REAL, start_date TEXT NOT NULL, end_date TEXT, addition_source INTEGER, create_timestamp TEXT, upd_timestamp TEXT);
      CREATE TABLE customer (_id INTEGER PRIMARY KEY AUTOINCREMENT, server_cid INTEGER, record_uuid TEXT, dirty_yn INTEGER NOT NULL DEFAULT 1, full_name TEXT NOT NULL, remark TEXT, follow_up_date TEXT, follow_up_comments TEXT, bill_name TEXT NOT NULL, locality TEXT, seq_no REAL, email TEXT, mobile1 TEXT, mobile2 TEXT, billing_address TEXT, delivery_address TEXT, last_bill_date TEXT, last_bill_amount REAL, last_payment_timestamp TEXT, last_payment_amount REAL, last_payment_mode TEXT, balance_amount REAL, unbilled_amount REAL, unbilled_date TEXT, addition_source INTEGER, create_timestamp TEXT, upd_timestamp TEXT, bill_type INTEGER, bill_frequency INTEGER, generate_bill INTEGER, is_paid_online INTEGER, customer_delivery_charge_in_cur REAL, active_yn INTEGER NOT NULL DEFAULT 1, status_date TEXT, gst_no TEXT, igst_applicable INTEGER, security_deposit REAL NOT NULL DEFAULT 0, due_date TEXT, customer_code TEXT, latitude REAL, longitude REAL, UNIQUE (full_name) ON CONFLICT IGNORE);
      CREATE TABLE subscription (_id INTEGER PRIMARY KEY AUTOINCREMENT, record_uuid TEXT, dirty_yn INTEGER NOT NULL DEFAULT 1, customer_id INTEGER, product_id INTEGER, qty REAL, start_date TEXT NOT NULL, end_date TEXT, addition_source INTEGER, create_timestamp TEXT, upd_timestamp TEXT);
      CREATE TABLE payment (_id INTEGER PRIMARY KEY AUTOINCREMENT, record_uuid TEXT, dirty_yn INTEGER NOT NULL DEFAULT 1, customer_id INTEGER, paid_amount REAL, discount REAL, payment_amount REAL, mode INTEGER, addition_source INTEGER, record_timestamp TEXT, create_timestamp TEXT, upd_timestamp TEXT, source_name TEXT, comment TEXT, image_url TEXT, signature BLOB);
      CREATE TABLE payment_backup (_id INTEGER PRIMARY KEY AUTOINCREMENT, record_uuid TEXT, dirty_yn INTEGER NOT NULL DEFAULT 1, customer_id INTEGER, paid_amount REAL, discount REAL, payment_amount REAL, mode INTEGER, addition_source INTEGER, record_timestamp TEXT, create_timestamp TEXT, upd_timestamp TEXT, source_name TEXT, comment TEXT, image_url TEXT, signature BLOB);
      CREATE TABLE shop_balance (_id INTEGER PRIMARY KEY AUTOINCREMENT, record_uuid TEXT, dirty_yn INTEGER NOT NULL DEFAULT 1, customer_id INTEGER, payment_amount REAL, type INTEGER, record_timestamp TEXT, create_timestamp TEXT, upd_timestamp TEXT, comment TEXT, image BLOB, date TEXT);
      CREATE TABLE sync_log (_id INTEGER PRIMARY KEY AUTOINCREMENT, table_name TEXT, local_version INTEGER, server_version INTEGER, last_sync_timestamp TEXT, last_sync_status INTEGER, create_timestamp TEXT, upd_timestamp TEXT);
      CREATE TABLE hardware_detail (_id INTEGER PRIMARY KEY AUTOINCREMENT, server_id INTEGER, record_uuid TEXT, dirty_yn INTEGER NOT NULL DEFAULT 1, c_id INTEGER, c_server_id TEXT, stb_name TEXT, membership_no TEXT, stb_no TEXT, card_no TEXT, addition_source INTEGER, create_timestamp TEXT, upd_timestamp TEXT, UNIQUE (server_id) ON CONFLICT IGNORE);
    `);
    return {
      sqlite,
      bridge: {
        dbQuery(sql, argsJson) {
          const args = JSON.parse(argsJson || '[]');
          return JSON.stringify(sqlite.prepare(sql).all(...args));
        },
        dbExec(sql, argsJson) {
          const args = JSON.parse(argsJson || '[]');
          sqlite.prepare(sql).run(...args);
        }
      }
    };
  }

  const { app, db: serverDb } = createApp(':memory:');
  const server = await new Promise(resolve => {
    const s = app.listen(0, '127.0.0.1', () => resolve(s));
  });
  const baseUrl = `http://127.0.0.1:${server.address().port}`;

  const nat1 = createMockNativeSqlite();
  const nat2 = createMockNativeSqlite();

  try {
    const db1 = new KBillDatabase({ storage: createMockStorage(), nativeBridge: nat1.bridge });
    db1.setMeta({ server_url: baseUrl, business_name: 'NativeBiz', business_type: 'cable' });
    const c1 = new SyncClient(db1);
    await c1.register({ email: 'nat@kbill.local', password: 'Password1!', business_name: 'NativeBiz', business_type: 'cable' });

    const cust = db1.addCustomer({ full_name: 'SQLite Customer', mobile1: '9999999999', balance_amount: 100 });
    const prod = db1.addProduct({ product_name: 'Base Pack', rate_amount: 200 });
    db1.updateProductRate(prod._id, 250);
    assert.equal(db1.getProductRate(prod._id), 250);

    // list() reads from SQLite and must preserve record_uuid & dirty_yn
    const listed = db1.list('customer');
    assert.equal(listed.length, 1);
    assert.ok(listed[0].record_uuid);
    assert.equal(listed[0].dirty_yn, 1);

    const push1 = await c1.syncNow();
    assert.equal(push1.pushed, 3); // customer + product + product_rate
    assert.equal(db1.list('customer')[0].dirty_yn, 0);

    // Create Collection Agent with edit_customer=true, add_customer=false
    const agent = await c1.createAgent({
      agent_name: 'Field Agent',
      phone: '8888888888',
      password: 'AgentPass1!',
      rbac: { edit_customer: true, add_customer: false, delete_customer: false }
    });
    assert.equal(agent.rbac.edit_customer, true);

    // Agent logs in on device 2 with native SQLite
    const db2 = new KBillDatabase({ storage: createMockStorage(), nativeBridge: nat2.bridge });
    db2.setMeta({ server_url: baseUrl });
    const c2 = new SyncClient(db2);
    await c2.login({ identifier: '8888888888', password: 'AgentPass1!' });
    const pull2 = await c2.syncNow();
    assert.equal(pull2.pulled, 3);
    assert.equal(db2.list('customer').length, 1);

    // Agent edits customer (is_new must be false so RBAC allows edit_customer!)
    const c2Cust = db2.list('customer')[0];
    db2.update('customer', c2Cust._id, { locality: 'Sector 9' });
    const push2 = await c2.syncNow();
    assert.equal(push2.pushed, 1);

    // Owner deletes customer and syncs deletion
    db1.remove('customer', cust._id);
    const pushDel = await c1.syncNow();
    assert.equal(pushDel.pushed, 1);

    // Agent pulls deletion -> removed from SQLite
    const pullDel = await c2.syncNow();
    assert.equal(pullDel.pulled, 1);
    assert.equal(db2.list('customer').length, 0);

    // importJson writes to native SQLite
    const backup = db1.exportJson();
    db2.importJson(backup);
    assert.equal(db2.list('product').length, 1);
  } finally {
    nat1.sqlite.close();
    nat2.sqlite.close();
    await new Promise(resolve => server.close(resolve));
    serverDb.close();
  }
});

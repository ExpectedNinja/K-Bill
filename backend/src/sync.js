const express = require('express');
const { authMiddleware } = require('./auth');

const ALLOWED_TABLES = new Set([
  'product',
  'product_rate',
  'customer',
  'subscription',
  'payment',
  'payment_backup',
  'shop_balance',
  'sync_log',
  'hardware_detail'
]);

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

function createSyncRouter(db) {
  const router = express.Router();
  router.use(authMiddleware(db));

  router.post('/push', (req, res) => {
    const changes = Array.isArray(req.body?.changes) ? req.body.changes : [];
    const ownerId = req.user.owner_id;

    for (const c of changes) {
      if (!ALLOWED_TABLES.has(c.table_name) || !c.record_uuid) {
        return res.status(400).json({ error: `Invalid change entry for table ${c.table_name}` });
      }
      const denied = checkAgentRbac(req.user, c);
      if (denied) {
        return res.status(403).json({ error: denied });
      }
    }

    const row = db.prepare('SELECT COALESCE(MAX(version), 0) AS max_ver FROM sync_records WHERE owner_id = ?').get(ownerId);
    let nextVer = row.max_ver;

    const upsert = db.prepare(`
      INSERT INTO sync_records (owner_id, table_name, record_uuid, data_json, version, upd_timestamp, deleted_yn)
      VALUES (?, ?, ?, ?, ?, ?, ?)
      ON CONFLICT(owner_id, table_name, record_uuid) DO UPDATE SET
        data_json = excluded.data_json,
        version = excluded.version,
        upd_timestamp = excluded.upd_timestamp,
        deleted_yn = excluded.deleted_yn
    `);

    const now = new Date().toISOString();
    let synced = 0;
    db.exec('BEGIN');
    try {
      for (const c of changes) {
        nextVer += 1;
        upsert.run(
          ownerId,
          c.table_name,
          String(c.record_uuid),
          JSON.stringify(c.data || {}),
          nextVer,
          c.upd_timestamp || now,
          c.deleted_yn ? 1 : 0
        );
        synced += 1;
      }
      db.exec('COMMIT');
    } catch (err) {
      db.exec('ROLLBACK');
      return res.status(500).json({ error: err.message });
    }

    res.json({ synced, server_version: nextVer });
  });

  router.get('/pull', (req, res) => {
    const since = Number(req.query.since_version || 0);
    const ownerId = req.user.owner_id;
    const rows = db.prepare(`
      SELECT table_name, record_uuid, data_json, version, upd_timestamp, deleted_yn
      FROM sync_records
      WHERE owner_id = ? AND version > ?
      ORDER BY version ASC
    `).all(ownerId, since);

    const maxRow = db.prepare('SELECT COALESCE(MAX(version), 0) AS max_ver FROM sync_records WHERE owner_id = ?').get(ownerId);
    const records = rows.map(r => ({
      table_name: r.table_name,
      record_uuid: r.record_uuid,
      data: JSON.parse(r.data_json),
      version: r.version,
      upd_timestamp: r.upd_timestamp,
      deleted_yn: r.deleted_yn
    }));
    res.json({ server_version: maxRow.max_ver, records });
  });

  return router;
}

module.exports = { createSyncRouter, ALLOWED_TABLES };

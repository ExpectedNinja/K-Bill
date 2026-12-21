const fs = require('node:fs');
const path = require('node:path');
const { DatabaseSync } = require('node:sqlite');

function initDb(dbPath = process.env.KBILL_DB_PATH || path.join(__dirname, '..', 'data', 'kbill.db')) {
  if (dbPath !== ':memory:') {
    fs.mkdirSync(path.dirname(dbPath), { recursive: true });
  }
  const db = new DatabaseSync(dbPath);
  db.exec(`
    PRAGMA journal_mode = WAL;
    CREATE TABLE IF NOT EXISTS users (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      email TEXT UNIQUE,
      phone TEXT UNIQUE,
      password_hash TEXT NOT NULL,
      business_name TEXT NOT NULL,
      business_type TEXT NOT NULL DEFAULT 'shopkeeper',
      role_name TEXT NOT NULL DEFAULT 'owner',
      parent_user_id INTEGER,
      rbac_json TEXT NOT NULL,
      created_at TEXT NOT NULL,
      updated_at TEXT NOT NULL
    );

    CREATE TABLE IF NOT EXISTS sync_records (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      owner_id INTEGER NOT NULL,
      table_name TEXT NOT NULL,
      record_uuid TEXT NOT NULL,
      data_json TEXT NOT NULL,
      version INTEGER NOT NULL,
      upd_timestamp TEXT NOT NULL,
      deleted_yn INTEGER NOT NULL DEFAULT 0,
      UNIQUE(owner_id, table_name, record_uuid)
    );

    CREATE INDEX IF NOT EXISTS idx_sync_owner_version ON sync_records(owner_id, version);
  `);
  return db;
}

module.exports = { initDb };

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
);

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
);

CREATE INDEX IF NOT EXISTS idx_sync_owner_ver
  ON sync_records(owner_id, version);

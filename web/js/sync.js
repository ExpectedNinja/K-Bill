(function (root, factory) {
  if (typeof module === 'object' && module.exports) {
    module.exports = factory();
  } else {
    root.KBillSync = factory();
  }
}(typeof self !== 'undefined' ? self : this, function () {
  class SyncClient {
    constructor(db, fetchImpl = null) {
      this.db = db;
      this.fetch = fetchImpl || (typeof fetch === 'function' ? fetch.bind(globalThis) : null);
    }

    _baseUrl() {
      return (this.db.getMeta().server_url || 'http://localhost:3420').replace(/\/+$/, '');
    }

    _headers() {
      const token = this.db.getMeta().auth_token;
      const h = { 'Content-Type': 'application/json' };
      if (token) h.Authorization = `Bearer ${token}`;
      return h;
    }

    async register({ email, phone, password, business_name, business_type }) {
      const res = await this.fetch(`${this._baseUrl()}/api/auth/register`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, phone, password, business_name, business_type })
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Registration failed');
      this.db.setMeta({
        auth_token: data.token,
        user_email: data.user.email || data.user.phone || '',
        role_name: data.user.role_name,
        rbac: data.user.rbac
      });
      return data;
    }

    async login({ identifier, password }) {
      const res = await this.fetch(`${this._baseUrl()}/api/auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ identifier, password })
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Login failed');
      this.db.setMeta({
        auth_token: data.token,
        user_email: data.user.email || data.user.phone || '',
        role_name: data.user.role_name,
        business_name: data.user.business_name,
        business_type: data.user.business_type,
        rbac: data.user.rbac
      });
      return data;
    }

    async syncNow() {
      const meta = this.db.getMeta();
      if (!meta.auth_token) throw new Error('Login required to sync with server');

      const tables = ['product', 'product_rate', 'customer', 'subscription', 'payment', 'shop_balance', 'hardware_detail'];
      const syncedUuids = this.db.store.synced_uuids || {};
      const changes = [];
      const pushedRows = [];
      for (const t of tables) {
        const rows = this.db.list(t);
        for (const r of rows) {
          if (Number(r.dirty_yn) === 1 && r.record_uuid) {
            changes.push({
              table_name: t,
              record_uuid: r.record_uuid,
              is_new: !syncedUuids[r.record_uuid],
              data: r,
              upd_timestamp: r.upd_timestamp
            });
            pushedRows.push({ table_name: t, record_uuid: r.record_uuid });
          }
        }
      }

      const pendingDeletes = Array.isArray(this.db.store.pending_deletes) ? [...this.db.store.pending_deletes] : [];
      for (const del of pendingDeletes) {
        if (tables.includes(del.table_name) && del.record_uuid) {
          changes.push({
            table_name: del.table_name,
            record_uuid: del.record_uuid,
            deleted_yn: 1,
            data: {},
            upd_timestamp: del.upd_timestamp
          });
        }
      }

      if (changes.length > 0) {
        const pushRes = await this.fetch(`${this._baseUrl()}/api/sync/push`, {
          method: 'POST',
          headers: this._headers(),
          body: JSON.stringify({ changes })
        });
        const pushData = await pushRes.json();
        if (!pushRes.ok) throw new Error(pushData.error || 'Sync push failed');
        for (const pr of pushedRows) {
          this.db.markSynced(pr.table_name, pr.record_uuid);
        }
        this.db.store.pending_deletes = [];
        this.db._saveStore();
      }

      const since = Number(meta.sync_version || 0);
      const pullRes = await this.fetch(`${this._baseUrl()}/api/sync/pull?since_version=${since}`, {
        headers: this._headers()
      });
      const pullData = await pullRes.json();
      if (!pullRes.ok) throw new Error(pullData.error || 'Sync pull failed');

      let applied = 0;
      for (const rec of (pullData.records || [])) {
        if (!tables.includes(rec.table_name)) continue;
        this.db.upsertFromSync(rec.table_name, rec.record_uuid, rec.data || {}, rec.deleted_yn);
        applied += 1;
      }
      this.db._saveStore();
      this.db.setMeta({ sync_version: pullData.server_version });
      return { pushed: changes.length, pulled: applied, server_version: pullData.server_version };
    }

    async listAgents() {
      const res = await this.fetch(`${this._baseUrl()}/api/agents`, { headers: this._headers() });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Failed to load agents');
      return data.agents || [];
    }

    async createAgent(payload) {
      const res = await this.fetch(`${this._baseUrl()}/api/agents`, {
        method: 'POST',
        headers: this._headers(),
        body: JSON.stringify(payload)
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Failed to create agent');
      return data.agent;
    }

    async updateAgentPermissions(agentId, rbac) {
      const res = await this.fetch(`${this._baseUrl()}/api/agents/${agentId}/permissions`, {
        method: 'PUT',
        headers: this._headers(),
        body: JSON.stringify({ rbac })
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Failed to update permissions');
      return data;
    }
  }

  return { SyncClient };
}));

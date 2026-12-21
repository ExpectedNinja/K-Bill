(function (root, factory) {
  if (typeof module === 'object' && module.exports) {
    module.exports = factory();
  } else {
    root.KBillDB = factory();
  }
}(typeof self !== 'undefined' ? self : this, function () {
  const TABLES = [
    'product',
    'product_rate',
    'customer',
    'subscription',
    'payment',
    'payment_backup',
    'shop_balance',
    'sync_log',
    'hardware_detail'
  ];

  const STORAGE_KEY = 'kbill_local_store_v1';

  function nowIso() {
    return new Date().toISOString();
  }

  function createEmptyStore() {
    const store = {
      meta: {
        business_name: '',
        business_type: 'shopkeeper',
        role_name: 'owner',
        language: 'en',
        pin_hash: '',
        biometric_enabled: false,
        server_url: 'http://localhost:3420',
        sync_version: 0,
        auth_token: '',
        user_email: '',
        rbac: null
      },
      counters: {},
      tables: {},
      pending_deletes: [],
      synced_uuids: {}
    };
    for (const t of TABLES) {
      store.counters[t] = 0;
      store.tables[t] = [];
    }
    return store;
  }

  class KBillDatabase {
    constructor(options = {}) {
      this.native = options.nativeBridge || (typeof window !== 'undefined' ? window.KBillNative : null);
      this.storage = options.storage || (typeof localStorage !== 'undefined' ? localStorage : null);
      this.store = this._loadStore();
    }

    hasNativeSqlite() {
      return Boolean(this.native && typeof this.native.dbQuery === 'function' && typeof this.native.dbExec === 'function');
    }

    _loadStore() {
      if (this.storage) {
        try {
          const raw = this.storage.getItem(STORAGE_KEY);
          if (raw) {
            const parsed = JSON.parse(raw);
            const empty = createEmptyStore();
            return {
              meta: { ...empty.meta, ...(parsed.meta || {}) },
              counters: { ...empty.counters, ...(parsed.counters || {}) },
              tables: { ...empty.tables, ...(parsed.tables || {}) },
              pending_deletes: Array.isArray(parsed.pending_deletes) ? parsed.pending_deletes : [],
              synced_uuids: parsed.synced_uuids && typeof parsed.synced_uuids === 'object' ? parsed.synced_uuids : {}
            };
          }
        } catch (_e) { /* fallback to empty */ }
      }
      return createEmptyStore();
    }

    _saveStore() {
      if (this.storage) {
        this.storage.setItem(STORAGE_KEY, JSON.stringify(this.store));
      }
    }

    getMeta() {
      return { ...this.store.meta };
    }

    setMeta(updates) {
      this.store.meta = { ...this.store.meta, ...updates };
      this._saveStore();
      return this.store.meta;
    }

    _nextId(table) {
      this.store.counters[table] = (this.store.counters[table] || 0) + 1;
      return this.store.counters[table];
    }

    _genUuid(table, id) {
      return `${table}-${id}-${Date.now().toString(36)}`;
    }

    list(table) {
      if (!TABLES.includes(table)) throw new Error(`Unknown table: ${table}`);
      if (this.hasNativeSqlite()) {
        try {
          const json = this.native.dbQuery(`SELECT * FROM ${table} ORDER BY _id DESC`, '[]');
          const rows = JSON.parse(json || '[]');
          this.store.tables[table] = rows;
          let maxId = this.store.counters[table] || 0;
          for (const r of rows) {
            if (Number(r._id) > maxId) maxId = Number(r._id);
          }
          this.store.counters[table] = maxId;
          return rows;
        } catch (_e) { /* fallback to local store */ }
      }
      return [...(this.store.tables[table] || [])].sort((a, b) => (b._id || 0) - (a._id || 0));
    }

    insert(table, record) {
      if (!TABLES.includes(table)) throw new Error(`Unknown table: ${table}`);
      const ts = nowIso();
      const id = this._nextId(table);
      const row = {
        ...record,
        _id: id,
        record_uuid: record.record_uuid || this._genUuid(table, id),
        create_timestamp: record.create_timestamp || ts,
        upd_timestamp: ts,
        dirty_yn: record.dirty_yn !== undefined ? record.dirty_yn : 1
      };
      this.store.tables[table].push(row);
      this._saveStore();

      if (this.hasNativeSqlite()) {
        this._syncRowToNativeSqlite(table, row, 'insert');
      }
      return row;
    }

    update(table, id, updates) {
      if (!TABLES.includes(table)) throw new Error(`Unknown table: ${table}`);
      const list = this.store.tables[table];
      const idx = list.findIndex(r => Number(r._id) === Number(id));
      if (idx === -1) return null;
      const updated = {
        ...list[idx],
        ...updates,
        _id: list[idx]._id,
        upd_timestamp: nowIso(),
        dirty_yn: 1
      };
      list[idx] = updated;
      this._saveStore();
      if (this.hasNativeSqlite()) {
        this._syncRowToNativeSqlite(table, updated, 'update');
      }
      return updated;
    }

    remove(table, id) {
      if (!TABLES.includes(table)) throw new Error(`Unknown table: ${table}`);
      const list = this.store.tables[table];
      const idx = list.findIndex(r => Number(r._id) === Number(id));
      if (idx === -1) return false;
      const removed = list[idx];
      list.splice(idx, 1);
      if (removed.record_uuid && table !== 'sync_log' && table !== 'payment_backup') {
        this.store.pending_deletes.push({
          table_name: table,
          record_uuid: removed.record_uuid,
          upd_timestamp: nowIso()
        });
      }
      this._saveStore();
      if (this.hasNativeSqlite()) {
        try {
          this.native.dbExec(`DELETE FROM ${table} WHERE _id = ?`, JSON.stringify([Number(id)]));
        } catch (_e) { /* ignore */ }
      }
      return removed;
    }

    _syncRowToNativeSqlite(table, row, mode) {
      try {
        const excluded = table === 'sync_log' ? ['record_uuid', 'dirty_yn', 'server_synced_yn'] : ['server_synced_yn'];
        const cols = Object.keys(row).filter(k => !excluded.includes(k));
        if (mode === 'insert') {
          const placeholders = cols.map(() => '?').join(',');
          const vals = cols.map(c => row[c] === undefined ? null : row[c]);
          this.native.dbExec(
            `INSERT OR REPLACE INTO ${table} (${cols.join(',')}) VALUES (${placeholders})`,
            JSON.stringify(vals)
          );
        } else {
          const setCols = cols.filter(c => c !== '_id');
          const assigns = setCols.map(c => `${c} = ?`).join(',');
          const vals = [...setCols.map(c => row[c] === undefined ? null : row[c]), row._id];
          this.native.dbExec(
            `UPDATE ${table} SET ${assigns} WHERE _id = ?`,
            JSON.stringify(vals)
          );
        }
      } catch (_e) { /* keep local store consistent */ }
    }

    markSynced(table, recordUuid) {
      this.store.synced_uuids[recordUuid] = true;
      const list = this.store.tables[table] || [];
      const row = list.find(r => r.record_uuid === recordUuid);
      if (row) row.dirty_yn = 0;
      if (this.hasNativeSqlite() && table !== 'sync_log') {
        try {
          this.native.dbExec(`UPDATE ${table} SET dirty_yn = 0 WHERE record_uuid = ?`, JSON.stringify([recordUuid]));
        } catch (_e) { /* ignore */ }
      }
    }

    upsertFromSync(table, recordUuid, data, deletedYn) {
      if (!TABLES.includes(table)) return;
      const list = this.store.tables[table];
      const idx = list.findIndex(x => x.record_uuid === recordUuid);
      if (Number(deletedYn) === 1) {
        if (idx !== -1) {
          const removedId = list[idx]._id;
          list.splice(idx, 1);
          if (this.hasNativeSqlite()) {
            try {
              this.native.dbExec(`DELETE FROM ${table} WHERE _id = ?`, JSON.stringify([removedId]));
            } catch (_e) { /* ignore */ }
          }
        }
        return;
      }
      this.store.synced_uuids[recordUuid] = true;
      if (idx !== -1) {
        const updated = { ...list[idx], ...data, _id: list[idx]._id, record_uuid: recordUuid, dirty_yn: 0 };
        list[idx] = updated;
        if (this.hasNativeSqlite()) this._syncRowToNativeSqlite(table, updated, 'update');
      } else {
        const nextId = this._nextId(table);
        const inserted = { ...data, _id: nextId, record_uuid: recordUuid, dirty_yn: 0 };
        list.push(inserted);
        if (this.hasNativeSqlite()) this._syncRowToNativeSqlite(table, inserted, 'insert');
      }
    }

    // --- Domain Operations ---
    addCustomer(data) {
      return this.insert('customer', {
        full_name: data.full_name,
        bill_name: data.bill_name || data.full_name,
        mobile1: data.mobile1 || '',
        mobile2: data.mobile2 || '',
        email: data.email || '',
        locality: data.locality || '',
        billing_address: data.billing_address || '',
        delivery_address: data.delivery_address || data.billing_address || '',
        seq_no: Number(data.seq_no || 0),
        balance_amount: Number(data.balance_amount || 0),
        unbilled_amount: Number(data.unbilled_amount || 0),
        security_deposit: Number(data.security_deposit || 0),
        gst_no: data.gst_no || '',
        due_date: data.due_date || '',
        customer_code: data.customer_code || `KB-${String(this.store.counters.customer + 1).padStart(4, '0')}`,
        latitude: data.latitude !== undefined ? Number(data.latitude) : null,
        longitude: data.longitude !== undefined ? Number(data.longitude) : null,
        active_yn: data.active_yn !== undefined ? Number(data.active_yn) : 1
      });
    }

    addProduct(data) {
      const prod = this.insert('product', {
        product_name: data.product_name,
        product_desc: data.product_desc || '',
        hsn_code: data.hsn_code || '',
        gst: Number(data.gst || 0),
        delivery_charge_in_cur: Number(data.delivery_charge_in_cur || 0),
        product_code: data.product_code || '',
        active_yn: 1
      });
      this.insert('product_rate', {
        product_id: prod._id,
        frequency_id: Number(data.frequency_id || 1),
        product_bill_type_id: Number(data.product_bill_type_id || 1),
        rate_amount: Number(data.rate_amount || 0),
        start_date: nowIso().slice(0, 10)
      });
      return prod;
    }

    getProductRate(productId) {
      const rates = this.store.tables.product_rate.filter(r => Number(r.product_id) === Number(productId));
      return rates.length ? Number(rates[rates.length - 1].rate_amount || 0) : 0;
    }

    updateProductRate(productId, newRate) {
      const rate = Number(newRate || 0);
      const rates = this.store.tables.product_rate.filter(r => Number(r.product_id) === Number(productId));
      if (rates.length) {
        return this.update('product_rate', rates[rates.length - 1]._id, { rate_amount: rate });
      }
      return this.insert('product_rate', {
        product_id: Number(productId),
        frequency_id: 1,
        product_bill_type_id: 1,
        rate_amount: rate,
        start_date: nowIso().slice(0, 10)
      });
    }

    addSubscription(customerId, productId, qty = 1) {
      return this.insert('subscription', {
        customer_id: Number(customerId),
        product_id: Number(productId),
        qty: Number(qty),
        start_date: nowIso().slice(0, 10)
      });
    }

    recordPayment({ customer_id, paid_amount, discount = 0, mode = 1, comment = '', source_name = 'K-Bill' }) {
      const paid = Number(paid_amount || 0);
      const disc = Number(discount || 0);
      const totalSettled = paid + disc;
      if (paid < 0 || disc < 0 || totalSettled <= 0) {
        throw new Error('Payment amount must be greater than zero');
      }
      const customer = this.store.tables.customer.find(c => Number(c._id) === Number(customer_id));
      if (!customer) throw new Error('Customer not found');

      const ts = nowIso();
      const pay = this.insert('payment', {
        customer_id: Number(customer_id),
        paid_amount: paid,
        discount: disc,
        payment_amount: totalSettled,
        mode: Number(mode),
        record_timestamp: ts,
        source_name,
        comment
      });

      this.insert('payment_backup', { ...pay, _id: undefined });

      const newBal = Number((Number(customer.balance_amount || 0) - totalSettled).toFixed(2));
      this.update('customer', customer._id, {
        balance_amount: newBal,
        last_payment_timestamp: ts,
        last_payment_amount: paid,
        last_payment_mode: String(mode)
      });

      return { payment: pay, new_balance: newBal };
    }

    generateCustomerBill(customerId, amountOverride = null) {
      const customer = this.store.tables.customer.find(c => Number(c._id) === Number(customerId));
      if (!customer) throw new Error('Customer not found');

      let billAmount = amountOverride !== null ? Number(amountOverride) : 0;
      if (amountOverride === null) {
        const subs = this.store.tables.subscription.filter(s => Number(s.customer_id) === Number(customerId));
        for (const s of subs) {
          const rate = this.getProductRate(s.product_id);
          billAmount += rate * Number(s.qty || 1);
        }
        billAmount += Number(customer.unbilled_amount || 0);
      }
      billAmount = Number(billAmount.toFixed(2));
      const newBal = Number((Number(customer.balance_amount || 0) + billAmount).toFixed(2));
      const today = nowIso().slice(0, 10);

      this.update('customer', customer._id, {
        balance_amount: newBal,
        last_bill_date: today,
        last_bill_amount: billAmount,
        unbilled_amount: 0
      });

      return { bill_amount: billAmount, new_balance: newBal };
    }

    // Shopkeeper Khata entry: type=1 -> Credit (Udhar, increases balance), type=2 -> Debit/Payment (Jama, decreases balance)
    addKhataEntry({ customer_id, amount, type = 1, comment = '' }) {
      const amt = Number(amount || 0);
      if (amt <= 0) throw new Error('Khata amount must be positive');
      const customer = this.store.tables.customer.find(c => Number(c._id) === Number(customer_id));
      if (!customer) throw new Error('Customer not found');

      const ts = nowIso();
      const entry = this.insert('shop_balance', {
        customer_id: Number(customer_id),
        payment_amount: amt,
        type: Number(type),
        record_timestamp: ts,
        date: ts.slice(0, 10),
        comment
      });

      const delta = Number(type) === 1 ? amt : -amt;
      const newBal = Number((Number(customer.balance_amount || 0) + delta).toFixed(2));
      this.update('customer', customer._id, { balance_amount: newBal });
      return { entry, new_balance: newBal };
    }

    addHardwareDetail({ customer_id, stb_name = '', stb_no = '', card_no = '', membership_no = '' }) {
      return this.insert('hardware_detail', {
        c_id: Number(customer_id),
        stb_name,
        stb_no,
        card_no,
        membership_no
      });
    }

    getDashboardMetrics() {
      const customers = this.store.tables.customer;
      const payments = this.store.tables.payment;
      const today = nowIso().slice(0, 10);
      const month = today.slice(0, 7);

      let activeCustomers = 0;
      let totalReceivable = 0;
      for (const c of customers) {
        if (Number(c.active_yn) === 1) activeCustomers += 1;
        const bal = Number(c.balance_amount || 0);
        if (bal > 0) totalReceivable += bal;
      }

      let todayCollection = 0;
      let monthlyCollection = 0;
      for (const p of payments) {
        const amt = Number(p.paid_amount || 0);
        const ts = String(p.record_timestamp || '');
        if (ts.startsWith(today)) todayCollection += amt;
        if (ts.startsWith(month)) monthlyCollection += amt;
      }

      return {
        active_customers: activeCustomers,
        total_customers: customers.length,
        total_receivable: Number(totalReceivable.toFixed(2)),
        today_collection: Number(todayCollection.toFixed(2)),
        monthly_collection: Number(monthlyCollection.toFixed(2))
      };
    }

    exportJson() {
      return JSON.stringify(this.store, null, 2);
    }

    importJson(jsonStr) {
      const parsed = JSON.parse(jsonStr);
      if (!parsed || !parsed.tables) throw new Error('Invalid K-Bill backup JSON');
      const empty = createEmptyStore();
      this.store = {
        meta: { ...empty.meta, ...(parsed.meta || {}) },
        counters: { ...empty.counters, ...(parsed.counters || {}) },
        tables: { ...empty.tables, ...(parsed.tables || {}) },
        pending_deletes: Array.isArray(parsed.pending_deletes) ? parsed.pending_deletes : [],
        synced_uuids: parsed.synced_uuids && typeof parsed.synced_uuids === 'object' ? parsed.synced_uuids : {}
      };
      this._saveStore();
      if (this.hasNativeSqlite()) {
        for (const t of TABLES) {
          try {
            this.native.dbExec(`DELETE FROM ${t}`, '[]');
            for (const row of (this.store.tables[t] || [])) {
              this._syncRowToNativeSqlite(t, row, 'insert');
            }
          } catch (_e) { /* ignore */ }
        }
      }
      return true;
    }

    exportCsv(table) {
      const rows = this.list(table);
      if (!rows.length) return '';
      const headers = Array.from(new Set(rows.flatMap(r => Object.keys(r))));
      const esc = v => {
        const s = v === null || v === undefined ? '' : String(v);
        return /[",\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
      };
      const lines = [headers.join(',')];
      for (const r of rows) {
        lines.push(headers.map(h => esc(r[h])).join(','));
      }
      return lines.join('\n');
    }
  }

  return { KBillDatabase, TABLES, createEmptyStore };
}));

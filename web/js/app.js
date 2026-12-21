(function () {
  const db = new KBillDB.KBillDatabase();
  const i18n = new KBillI18n.I18nEngine();
  const sync = new KBillSync.SyncClient(db);
  const roles = KBillRoles;
  const bridge = KBillBridge;

  let currentTab = 'dashboard';
  let unlocked = false;
  let searchQuery = '';

  const mainEl = document.getElementById('app-main');
  const modalRoot = document.getElementById('modal-root');
  const toastRoot = document.getElementById('toast-root');
  const navEl = document.getElementById('bottom-nav');

  function t(key, fallback) {
    return i18n.t(key, fallback);
  }

  function esc(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function money(n) {
    return '₹' + Number(n || 0).toFixed(2);
  }

  let toastTimer = null;
  function showToast(msg) {
    toastRoot.textContent = msg;
    toastRoot.classList.remove('hidden');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toastRoot.classList.add('hidden'), 2600);
  }

  function openModal(title, bodyHtml, onMount) {
    modalRoot.innerHTML = `
      <div class="modal">
        <div class="modal-header">
          <strong>${esc(title)}</strong>
          <button class="btn btn-sm" id="modal-close-btn">${esc(t('close', 'Close'))}</button>
        </div>
        <div id="modal-body">${bodyHtml}</div>
      </div>
    `;
    modalRoot.classList.remove('hidden');
    document.getElementById('modal-close-btn').onclick = closeModal;
    modalRoot.onclick = (e) => { if (e.target === modalRoot) closeModal(); };
    if (onMount) onMount(document.getElementById('modal-body'));
  }

  let modalDirty = false;
  function closeModal() {
    modalRoot.classList.add('hidden');
    modalRoot.innerHTML = '';
    if (modalDirty) {
      modalDirty = false;
      render();
    }
  }

  function currentUserContext() {
    const meta = db.getMeta();
    return {
      role_name: meta.role_name || 'owner',
      rbac: meta.rbac || roles.ownerPermissions()
    };
  }

  function can(flag) {
    return roles.can(currentUserContext(), flag);
  }

  function updateHeader() {
    const meta = db.getMeta();
    const v = roles.getVertical(meta.business_type);
    document.getElementById('hdr-business').textContent = meta.business_name || 'K-Bill';
    document.getElementById('hdr-vertical').textContent = `${v.label} • ${meta.role_name === 'collection_agent' ? 'Agent' : 'Owner'}`;
  }

  function renderOnboarding() {
    navEl.classList.add('hidden');
    const langOpts = KBillI18n.LANGUAGES.map(l => `<option value="${l.code}">${esc(l.name)}</option>`).join('');
    const vertOpts = roles.BUSINESS_VERTICALS.map(v => `<option value="${v.id}">${esc(v.label)}</option>`).join('');
    mainEl.innerHTML = `
      <div class="card">
        <h2 style="margin-top:0">Welcome to K-Bill</h2>
        <p style="color:var(--muted);margin-top:0">Offline-first billing, khata &amp; collection. Works 100% locally without internet.</p>
        <div class="field">
          <label>Business Name</label>
          <input class="input" id="ob-bname" placeholder="e.g. Sharma Cable &amp; Store" />
        </div>
        <div class="field">
          <label>Business Type / Vertical</label>
          <select id="ob-btype">${vertOpts}</select>
        </div>
        <div class="field">
          <label>Language</label>
          <select id="ob-lang">${langOpts}</select>
        </div>
        <div class="field">
          <label>Optional 4-Digit App PIN (leave blank to skip)</label>
          <input class="input" id="ob-pin" type="password" inputmode="numeric" maxlength="6" placeholder="Optional PIN" />
        </div>
        <button class="btn btn-primary btn-block" id="ob-start">Start Using K-Bill</button>
      </div>
    `;
    document.getElementById('ob-start').onclick = async () => {
      const bname = document.getElementById('ob-bname').value.trim() || 'My K-Bill Business';
      const btype = document.getElementById('ob-btype').value;
      const lang = document.getElementById('ob-lang').value;
      const pin = document.getElementById('ob-pin').value.trim();
      db.setMeta({ business_name: bname, business_type: btype, language: lang, pin_hash: pin });
      await i18n.load(lang);
      unlocked = true;
      navEl.classList.remove('hidden');
      render();
    };
  }

  function renderLockScreen() {
    navEl.classList.add('hidden');
    const meta = db.getMeta();
    mainEl.innerHTML = `
      <div class="card" style="max-width:400px;margin:40px auto">
        <h2 style="margin-top:0">K-Bill Locked</h2>
        <p style="color:var(--muted)">Enter your PIN or use Biometric unlock.</p>
        <div class="field">
          <label>PIN</label>
          <input class="input" id="lock-pin" type="password" inputmode="numeric" placeholder="Enter PIN" />
        </div>
        <div class="row">
          <button class="btn btn-primary" style="flex:1" id="lock-submit">Unlock</button>
          ${meta.biometric_enabled ? '<button class="btn" id="lock-bio">Biometric</button>' : ''}
        </div>
      </div>
    `;
    document.getElementById('lock-submit').onclick = () => {
      const entered = document.getElementById('lock-pin').value.trim();
      if (entered === meta.pin_hash) {
        unlocked = true;
        navEl.classList.remove('hidden');
        render();
      } else {
        showToast('Incorrect PIN');
      }
    };
    const bioBtn = document.getElementById('lock-bio');
    if (bioBtn) {
      bioBtn.onclick = async () => {
        const ok = await bridge.authenticateBiometric();
        if (ok) {
          unlocked = true;
          navEl.classList.remove('hidden');
          render();
        } else {
          showToast('Biometric authentication failed');
        }
      };
    }
  }

  function renderDashboard() {
    const meta = db.getMeta();
    const archetype = roles.getArchetype(meta.business_type, meta.role_name);
    const vertical = roles.getVertical(meta.business_type);
    const metrics = db.getDashboardMetrics();
    const customers = db.list('customer');
    const pendingCustomers = customers.filter(c => Number(c.balance_amount || 0) > 0).slice(0, 6);

    const showMonthly = can('KEY_SHOW_MONTHLY_COLLECTION');
    let quickActions = '';
    if (archetype === 'khata') {
      quickActions = `
        <button class="btn btn-primary" id="qa-khata-credit">+ ${esc(t('khata_credit', 'Credit (Udhar)'))}</button>
        <button class="btn" id="qa-collect">+ ${esc(t('khata_debit', 'Payment (Jama)'))}</button>
      `;
    } else if (archetype === 'daily') {
      quickActions = `
        <button class="btn btn-primary" id="qa-daily-deliver">Log Daily ${esc(vertical.unit)}</button>
        <button class="btn" id="qa-collect">${esc(t('collect_payment', 'Collect Payment'))}</button>
      `;
    } else if (archetype === 'subscription') {
      quickActions = `
        ${can('can_generate_bill') ? `<button class="btn btn-primary" id="qa-gen-all-bills">${esc(t('generate_bill', 'Generate Bills'))}</button>` : ''}
        ${can('KEY_COLLECT_PAYMEMT') ? `<button class="btn" id="qa-collect">${esc(t('collect_payment', 'Collect Payment'))}</button>` : ''}
      `;
    } else {
      quickActions = `
        ${can('KEY_COLLECT_PAYMEMT') ? `<button class="btn btn-primary" id="qa-collect">${esc(t('collect_payment', 'Collect Payment'))}</button>` : ''}
        ${can('add_customer') ? `<button class="btn" id="qa-add-cust">${esc(t('add_customer', 'Add Customer'))}</button>` : ''}
      `;
    }

    mainEl.innerHTML = `
      <div class="grid-2">
        <div class="stat-card">
          <div class="stat-label">${esc(t('today_collection', "Today's Collection"))}</div>
          <div class="stat-value accent">${money(metrics.today_collection)}</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">${esc(t('total_receivable', 'Total Receivable'))}</div>
          <div class="stat-value danger">${money(metrics.total_receivable)}</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">${esc(t('active_customers', 'Active Customers'))}</div>
          <div class="stat-value">${metrics.active_customers} / ${metrics.total_customers}</div>
        </div>
        ${showMonthly ? `
        <div class="stat-card">
          <div class="stat-label">${esc(t('monthly_collection', 'Monthly Collection'))}</div>
          <div class="stat-value">${money(metrics.monthly_collection)}</div>
        </div>` : ''}
      </div>

      <div class="card">
        <div class="card-title">${esc(vertical.label)} — Quick Actions</div>
        <div class="row">
          ${quickActions}
          ${can('add_customer') ? `<button class="btn" id="qa-new-cust">+ ${esc(t('customer', 'Customer'))}</button>` : ''}
        </div>
      </div>

      <div class="card">
        <div class="card-title">${esc(t('pending', 'Pending'))} ${esc(t('balance', 'Balances'))}</div>
        <div class="list">
          ${pendingCustomers.length ? pendingCustomers.map(c => `
            <div class="list-item" data-cust-id="${c._id}">
              <div class="list-item-main">
                <div class="list-item-title">${esc(c.full_name)}</div>
                <div class="list-item-sub">${esc(c.mobile1 || c.locality || c.customer_code)}</div>
              </div>
              <div class="row">
                <span class="badge badge-red">${money(c.balance_amount)}</span>
                ${can('KEY_COLLECT_PAYMEMT') ? `<button class="btn btn-sm btn-primary btn-quick-pay" data-id="${c._id}">Pay</button>` : ''}
              </div>
            </div>
          `).join('') : '<div style="color:var(--muted)">No pending dues. Add a customer or generate bills.</div>'}
        </div>
      </div>
    `;

    const addCustBtn = document.getElementById('qa-new-cust') || document.getElementById('qa-add-cust');
    if (addCustBtn) addCustBtn.onclick = () => openAddCustomerModal();
    const collectBtn = document.getElementById('qa-collect');
    if (collectBtn) collectBtn.onclick = () => openQuickCollectModal();
    const khataBtn = document.getElementById('qa-khata-credit');
    if (khataBtn) khataBtn.onclick = () => openKhataModal(1);
    const genAllBtn = document.getElementById('qa-gen-all-bills');
    if (genAllBtn) genAllBtn.onclick = () => {
      const active = db.list('customer').filter(c => Number(c.active_yn) === 1);
      let count = 0;
      for (const c of active) {
        const res = db.generateCustomerBill(c._id);
        if (res.bill_amount > 0) count++;
      }
      showToast(`Generated bills for ${count} customers`);
      render();
    };
    const dailyBtn = document.getElementById('qa-daily-deliver');
    if (dailyBtn) dailyBtn.onclick = () => openDailyDeliveryModal();

    mainEl.querySelectorAll('.btn-quick-pay').forEach(btn => {
      btn.onclick = (e) => {
        e.stopPropagation();
        openCollectModal(Number(btn.dataset.id));
      };
    });
    mainEl.querySelectorAll('.list-item[data-cust-id]').forEach(el => {
      el.onclick = () => openCustomerDetailModal(Number(el.dataset.custId));
    });
  }

  function renderCustomers() {
    function renderCustomerList() {
      const listEl = document.getElementById('cust-list');
      if (!listEl) return;
      const customers = db.list('customer').filter(c => {
        if (!searchQuery) return true;
        const q = searchQuery.toLowerCase();
        return (c.full_name || '').toLowerCase().includes(q) ||
               (c.mobile1 || '').toLowerCase().includes(q) ||
               (c.customer_code || '').toLowerCase().includes(q) ||
               (c.locality || '').toLowerCase().includes(q);
      });
      listEl.innerHTML = customers.length ? customers.map(c => `
        <div class="list-item" data-cust-id="${c._id}">
          <div class="list-item-main">
            <div class="list-item-title">${esc(c.full_name)} <span class="badge">${esc(c.customer_code || '')}</span> ${Number(c.active_yn) === 0 ? '<span class="badge badge-red">Inactive</span>' : ''}</div>
            <div class="list-item-sub">${esc(c.mobile1 || 'No phone')} • ${esc(c.locality || 'No area')}</div>
          </div>
          <span class="badge ${Number(c.balance_amount) > 0 ? 'badge-red' : 'badge-green'}">${money(c.balance_amount)}</span>
        </div>
      `).join('') : '<div class="card" style="color:var(--muted)">No customers found.</div>';

      listEl.querySelectorAll('.list-item[data-cust-id]').forEach(el => {
        el.onclick = () => openCustomerDetailModal(Number(el.dataset.custId));
      });
    }

    mainEl.innerHTML = `
      <div class="row">
        <input class="input" id="cust-search" style="flex:1" placeholder="${esc(t('search', 'Search'))} name, mobile, code..." value="${esc(searchQuery)}" />
        ${can('add_customer') ? `<button class="btn btn-primary" id="btn-add-cust">+ ${esc(t('add_customer', 'Add'))}</button>` : ''}
      </div>
      <div class="list" id="cust-list"></div>
    `;

    renderCustomerList();
    document.getElementById('cust-search').oninput = (e) => {
      searchQuery = e.target.value;
      renderCustomerList();
    };
    const addBtn = document.getElementById('btn-add-cust');
    if (addBtn) addBtn.onclick = () => openAddCustomerModal();
  }

  function renderProducts() {
    const products = db.list('product');
    mainEl.innerHTML = `
      <div class="row">
        <h3 style="margin:0;flex:1">${esc(t('product', 'Products & Plans'))}</h3>
        ${can('KEY_ADD_PRODUCT') ? `<button class="btn btn-primary" id="btn-add-prod">+ ${esc(t('add_product', 'Add Product'))}</button>` : ''}
      </div>
      <div class="list">
        ${products.length ? products.map(p => {
          const rate = db.getProductRate(p._id);
          return `
            <div class="list-item">
              <div class="list-item-main">
                <div class="list-item-title">${esc(p.product_name)}</div>
                <div class="list-item-sub">${esc(p.product_desc || 'Standard Plan')} • GST ${Number(p.gst || 0)}%</div>
              </div>
              <div class="row">
                <span class="badge badge-green">${money(rate)}</span>
                ${can('KEY_EDIT_PRODUCT_RATE') ? `<button class="btn btn-sm btn-edit-rate" data-id="${p._id}" data-rate="${rate}">Rate</button>` : ''}
                ${can('KEY_DELETE_PRODUCT') ? `<button class="btn btn-sm btn-danger btn-del-prod" data-id="${p._id}">Del</button>` : ''}
              </div>
            </div>
          `;
        }).join('') : '<div class="card" style="color:var(--muted)">No products or plans yet.</div>'}
      </div>
    `;
    const addBtn = document.getElementById('btn-add-prod');
    if (addBtn) addBtn.onclick = () => openAddProductModal();
    mainEl.querySelectorAll('.btn-edit-rate').forEach(btn => {
      btn.onclick = () => {
        const pid = Number(btn.dataset.id);
        openModal('Edit Product Rate', `
          <div class="field"><label>New Rate (₹)</label><input class="input" id="er-rate" type="number" value="${esc(btn.dataset.rate)}" /></div>
          <button class="btn btn-primary btn-block" id="er-save">${esc(t('save', 'Save'))}</button>
        `, () => {
          document.getElementById('er-save').onclick = () => {
            db.updateProductRate(pid, Number(document.getElementById('er-rate').value || 0));
            closeModal();
            showToast('Rate updated');
            renderProducts();
          };
        });
      };
    });
    mainEl.querySelectorAll('.btn-del-prod').forEach(btn => {
      btn.onclick = () => {
        db.remove('product', Number(btn.dataset.id));
        showToast('Product removed');
        renderProducts();
      };
    });
  }

  function renderReports() {
    const metrics = db.getDashboardMetrics();
    const payments = db.list('payment').slice(0, 20);
    const customers = db.list('customer');
    const custName = id => (customers.find(c => Number(c._id) === Number(id)) || {}).full_name || `#${id}`;

    mainEl.innerHTML = `
      <div class="grid-3">
        <div class="stat-card">
          <div class="stat-label">${esc(t('today_collection', "Today's Collection"))}</div>
          <div class="stat-value accent">${money(metrics.today_collection)}</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">${esc(t('monthly_collection', 'Monthly Collection'))}</div>
          <div class="stat-value">${money(metrics.monthly_collection)}</div>
        </div>
        <div class="stat-card">
          <div class="stat-label">${esc(t('total_receivable', 'Receivable'))}</div>
          <div class="stat-value danger">${money(metrics.total_receivable)}</div>
        </div>
      </div>

      <div class="card">
        <div class="card-title">Backup, Restore &amp; Export</div>
        <div class="row">
          <button class="btn btn-sm" id="exp-cust-csv">Customers CSV</button>
          <button class="btn btn-sm" id="exp-pay-csv">Payments CSV</button>
          <button class="btn btn-sm btn-primary" id="exp-json">${esc(t('export_json', 'Backup JSON'))}</button>
          <label class="btn btn-sm" style="cursor:pointer">
            ${esc(t('import_json', 'Restore JSON'))}
            <input type="file" id="imp-json" accept=".json" class="hidden" />
          </label>
        </div>
      </div>

      <div class="card">
        <div class="card-title">Recent Payments</div>
        <div class="list">
          ${payments.length ? payments.map(p => `
            <div class="list-item">
              <div class="list-item-main">
                <div class="list-item-title">${esc(custName(p.customer_id))}</div>
                <div class="list-item-sub">${esc((p.record_timestamp || '').slice(0, 16).replace('T', ' '))} • ${esc(p.comment || 'Payment')}</div>
              </div>
              <div class="row">
                <span class="badge badge-green">${money(p.paid_amount)}</span>
                ${can('can_delete_bill_or_payment') ? `<button class="btn btn-sm btn-danger btn-del-pay" data-id="${p._id}">Del</button>` : ''}
              </div>
            </div>
          `).join('') : '<div style="color:var(--muted)">No payments recorded yet.</div>'}
        </div>
      </div>
    `;

    mainEl.querySelectorAll('.btn-del-pay').forEach(btn => {
      btn.onclick = () => {
        db.remove('payment', Number(btn.dataset.id));
        showToast('Payment deleted');
        renderReports();
      };
    });

    function downloadFile(filename, content, mime) {
      const blob = new Blob([content], { type: mime });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = filename;
      a.click();
      URL.revokeObjectURL(url);
    }

    document.getElementById('exp-cust-csv').onclick = () => downloadFile('kbill-customers.csv', db.exportCsv('customer'), 'text/csv');
    document.getElementById('exp-pay-csv').onclick = () => downloadFile('kbill-payments.csv', db.exportCsv('payment'), 'text/csv');
    document.getElementById('exp-json').onclick = () => downloadFile(`kbill-backup-${new Date().toISOString().slice(0, 10)}.json`, db.exportJson(), 'application/json');
    document.getElementById('imp-json').onchange = (e) => {
      const file = e.target.files[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = () => {
        try {
          db.importJson(reader.result);
          showToast('Backup restored successfully');
          render();
        } catch (err) {
          showToast(err.message);
        }
      };
      reader.readAsText(file);
    };
  }

  function renderSettings() {
    const meta = db.getMeta();
    const langOpts = KBillI18n.LANGUAGES.map(l => `<option value="${l.code}" ${meta.language === l.code ? 'selected' : ''}>${esc(l.name)}</option>`).join('');
    const vertOpts = roles.BUSINESS_VERTICALS.map(v => `<option value="${v.id}" ${meta.business_type === v.id ? 'selected' : ''}>${esc(v.label)}</option>`).join('');

    mainEl.innerHTML = `
      <div class="card">
        <div class="card-title">Business &amp; Localization</div>
        <div class="field">
          <label>Business Name</label>
          <input class="input" id="set-bname" value="${esc(meta.business_name)}" />
        </div>
        <div class="field">
          <label>Business Vertical (All 13 Bix42 Verticals)</label>
          <select id="set-btype">${vertOpts}</select>
        </div>
        <div class="field">
          <label>${esc(t('language', 'Language'))} (9 Languages)</label>
          <select id="set-lang">${langOpts}</select>
        </div>
        <button class="btn btn-primary" id="set-save-biz">${esc(t('save', 'Save'))}</button>
      </div>

      <div class="card">
        <div class="card-title">${esc(t('app_lock', 'App Lock (PIN / Biometric)'))}</div>
        <div class="field">
          <label>PIN (leave blank to disable)</label>
          <input class="input" id="set-pin" type="password" inputmode="numeric" value="${esc(meta.pin_hash || '')}" />
        </div>
        <label class="row" style="margin-bottom:10px;cursor:pointer">
          <input type="checkbox" id="set-bio" ${meta.biometric_enabled ? 'checked' : ''} />
          <span>Enable Android Biometric Unlock</span>
        </label>
        <button class="btn" id="set-save-lock">Save Security Settings</button>
      </div>

      <div class="card">
        <div class="card-title">${esc(t('server_sync', 'Server Sync & Multi-Device'))}</div>
        <div class="field">
          <label>Sync Server URL</label>
          <input class="input" id="set-server" value="${esc(meta.server_url || 'http://localhost:3420')}" />
        </div>
        <div class="row">
          ${meta.auth_token
            ? `<span class="badge badge-green">Logged in as ${esc(meta.user_email)}</span>
               <button class="btn btn-sm" id="set-sync-now">Sync Now</button>
               <button class="btn btn-sm btn-danger" id="set-logout">${esc(t('logout', 'Logout'))}</button>`
            : `<button class="btn btn-primary" id="set-open-login">${esc(t('login', 'Login / Register'))}</button>`
          }
          ${meta.auth_token && meta.role_name === 'owner' ? `<button class="btn btn-sm" id="set-manage-agents">${esc(t('collection_agents', 'Collection Agents'))}</button>` : ''}
        </div>
      </div>
    `;

    document.getElementById('set-save-biz').onclick = async () => {
      const bname = document.getElementById('set-bname').value.trim();
      const btype = document.getElementById('set-btype').value;
      const lang = document.getElementById('set-lang').value;
      db.setMeta({ business_name: bname, business_type: btype, language: lang });
      await i18n.load(lang);
      showToast('Settings saved');
      render();
    };

    document.getElementById('set-save-lock').onclick = () => {
      const pin = document.getElementById('set-pin').value.trim();
      const bio = document.getElementById('set-bio').checked;
      db.setMeta({ pin_hash: pin, biometric_enabled: bio });
      showToast('Security updated');
    };

    const loginBtn = document.getElementById('set-open-login');
    if (loginBtn) loginBtn.onclick = () => openAuthModal();

    const logoutBtn = document.getElementById('set-logout');
    if (logoutBtn) logoutBtn.onclick = () => {
      db.setMeta({ auth_token: '', user_email: '', role_name: 'owner', rbac: null });
      showToast('Logged out (offline mode active)');
      render();
    };

    const syncBtn = document.getElementById('set-sync-now');
    if (syncBtn) syncBtn.onclick = () => runSync();

    const agentsBtn = document.getElementById('set-manage-agents');
    if (agentsBtn) agentsBtn.onclick = () => openAgentsModal();
  }

  // --- Modals ---
  function openAddCustomerModal() {
    openModal(t('add_customer', 'Add Customer'), `
      <div class="row" style="margin-bottom:10px">
        <button class="btn btn-sm" id="mc-import-contact">${esc(t('import_contact', 'Import Contact'))}</button>
        <button class="btn btn-sm" id="mc-gps">${esc(t('tag_gps', 'Tag GPS Location'))}</button>
      </div>
      <div class="field"><label>Full Name *</label><input class="input" id="mc-name" /></div>
      <div class="field"><label>Mobile</label><input class="input" id="mc-mobile" type="tel" /></div>
      <div class="field"><label>Area / Locality</label><input class="input" id="mc-area" /></div>
      <div class="field"><label>Opening Balance (₹)</label><input class="input" id="mc-bal" type="number" value="0" /></div>
      <div id="mc-gps-status" style="font-size:12px;color:var(--muted);margin-bottom:8px"></div>
      <button class="btn btn-primary btn-block" id="mc-save">${esc(t('save', 'Save'))}</button>
    `, () => {
      let coords = { latitude: null, longitude: null };
      document.getElementById('mc-import-contact').onclick = async () => {
        const contact = await bridge.pickContact();
        if (contact) {
          if (contact.name) document.getElementById('mc-name').value = contact.name;
          if (contact.phone) document.getElementById('mc-mobile').value = contact.phone;
        } else {
          showToast('Contact picker available on Android');
        }
      };
      document.getElementById('mc-gps').onclick = async () => {
        const loc = await bridge.getCurrentLocation();
        if (loc) {
          coords = loc;
          document.getElementById('mc-gps-status').textContent = `GPS: ${loc.latitude.toFixed(5)}, ${loc.longitude.toFixed(5)}`;
        } else {
          showToast('Location unavailable');
        }
      };
      document.getElementById('mc-save').onclick = () => {
        const name = document.getElementById('mc-name').value.trim();
        if (!name) return showToast('Name is required');
        db.addCustomer({
          full_name: name,
          mobile1: document.getElementById('mc-mobile').value.trim(),
          locality: document.getElementById('mc-area').value.trim(),
          balance_amount: Number(document.getElementById('mc-bal').value || 0),
          latitude: coords.latitude,
          longitude: coords.longitude
        });
        closeModal();
        showToast('Customer added');
        render();
      };
    });
  }

  function openAddProductModal() {
    openModal(t('add_product', 'Add Product'), `
      <div class="field"><label>Product / Plan Name *</label><input class="input" id="mp-name" /></div>
      <div class="field"><label>Rate / Price (₹) *</label><input class="input" id="mp-rate" type="number" value="0" /></div>
      <div class="field"><label>GST (%)</label><input class="input" id="mp-gst" type="number" value="0" /></div>
      <div class="field"><label>Description</label><input class="input" id="mp-desc" /></div>
      <button class="btn btn-primary btn-block" id="mp-save">${esc(t('save', 'Save'))}</button>
    `, () => {
      document.getElementById('mp-save').onclick = () => {
        const name = document.getElementById('mp-name').value.trim();
        if (!name) return showToast('Product name required');
        db.addProduct({
          product_name: name,
          rate_amount: Number(document.getElementById('mp-rate').value || 0),
          gst: Number(document.getElementById('mp-gst').value || 0),
          product_desc: document.getElementById('mp-desc').value.trim()
        });
        closeModal();
        showToast('Product saved');
        render();
      };
    });
  }

  function openCustomerDetailModal(customerId) {
    const c = db.list('customer').find(x => Number(x._id) === Number(customerId));
    if (!c) return;
    const meta = db.getMeta();
    const v = roles.getVertical(meta.business_type);
    const products = db.list('product');
    const subs = db.list('subscription').filter(s => Number(s.customer_id) === Number(c._id));
    const qrSvg = KBillQR.generateSvg(`KBILL:${c.customer_code}:${c.full_name}`, 110);

    openModal(c.full_name, `
      <div class="row" style="justify-content:space-between;margin-bottom:12px">
        <div>
          <div class="badge">${esc(c.customer_code)}</div>
          <div style="font-size:22px;font-weight:800;margin-top:4px;color:${Number(c.balance_amount) > 0 ? 'var(--danger)' : 'var(--accent)'}">
            ${money(c.balance_amount)}
          </div>
          <div style="font-size:12px;color:var(--muted)">${esc(c.mobile1 || 'No mobile')} • ${esc(c.locality || '')}</div>
          ${c.latitude ? `<div style="font-size:11px;color:var(--info)">GPS: ${Number(c.latitude).toFixed(4)}, ${Number(c.longitude).toFixed(4)}</div>` : ''}
        </div>
        <div>${qrSvg}</div>
      </div>

      <div class="row" style="margin-bottom:12px">
        ${can('KEY_COLLECT_PAYMEMT') ? `<button class="btn btn-primary btn-sm" id="cd-pay">Collect Payment</button>` : ''}
        ${can('can_generate_bill') ? `<button class="btn btn-sm" id="cd-bill">Generate Bill</button>` : ''}
        ${can('edit_customer') ? `<button class="btn btn-sm" id="cd-edit">Edit</button>` : ''}
        ${can('customer_status') ? `<button class="btn btn-sm" id="cd-toggle">${Number(c.active_yn) === 1 ? 'Deactivate' : 'Activate'}</button>` : ''}
        <button class="btn btn-sm" id="cd-print">Print</button>
        <button class="btn btn-sm" id="cd-wa">WhatsApp</button>
        <button class="btn btn-sm" id="cd-pdf">PDF</button>
      </div>

      ${can('update_sub') && products.length ? `
        <div class="card" style="margin-bottom:10px">
          <div class="card-title">Assign Plan / Subscription</div>
          <div class="row">
            <select id="cd-prod" style="flex:1">${products.map(p => `<option value="${p._id}">${esc(p.product_name)} (${money(db.getProductRate(p._id))})</option>`).join('')}</select>
            <input class="input" id="cd-qty" type="number" value="1" style="width:70px" />
            <button class="btn btn-sm btn-primary" id="cd-add-sub">Assign</button>
          </div>
          <div style="margin-top:8px;font-size:12px;color:var(--muted)">
            Active: ${subs.map(s => {
              const p = products.find(pr => Number(pr._id) === Number(s.product_id));
              return p ? `${esc(p.product_name)} x${s.qty}` : `#${s.product_id}`;
            }).join(', ') || 'None'}
          </div>
        </div>
      ` : ''}

      ${v.hasHardware ? `
        <div class="card" style="margin-bottom:10px">
          <div class="card-title">STB / Hardware Detail</div>
          <div class="row">
            <input class="input" id="cd-stb" placeholder="STB / Router No" style="flex:1" />
            <button class="btn btn-sm" id="cd-save-stb">Save</button>
          </div>
        </div>
      ` : ''}

      ${can('delete_customer') ? `<button class="btn btn-danger btn-sm btn-block" id="cd-del">Delete Customer</button>` : ''}
    `, () => {
      const payBtn = document.getElementById('cd-pay');
      if (payBtn) payBtn.onclick = () => { closeModal(); openCollectModal(c._id); };

      const billBtn = document.getElementById('cd-bill');
      if (billBtn) billBtn.onclick = () => {
        const res = db.generateCustomerBill(c._id);
        modalDirty = true;
        showToast(`Billed ${money(res.bill_amount)}`);
        openCustomerDetailModal(c._id);
      };

      const editBtn = document.getElementById('cd-edit');
      if (editBtn) editBtn.onclick = () => {
        openModal(`Edit — ${c.full_name}`, `
          <div class="field"><label>Full Name *</label><input class="input" id="ec-name" value="${esc(c.full_name)}" /></div>
          <div class="field"><label>Mobile</label><input class="input" id="ec-mobile" type="tel" value="${esc(c.mobile1 || '')}" /></div>
          <div class="field"><label>Area / Locality</label><input class="input" id="ec-area" value="${esc(c.locality || '')}" /></div>
          <button class="btn btn-primary btn-block" id="ec-save">${esc(t('save', 'Save'))}</button>
        `, () => {
          document.getElementById('ec-save').onclick = () => {
            const name = document.getElementById('ec-name').value.trim();
            if (!name) return showToast('Name is required');
            db.update('customer', c._id, {
              full_name: name,
              bill_name: name,
              mobile1: document.getElementById('ec-mobile').value.trim(),
              locality: document.getElementById('ec-area').value.trim()
            });
            modalDirty = true;
            showToast('Customer updated');
            openCustomerDetailModal(c._id);
          };
        });
      };

      const toggleBtn = document.getElementById('cd-toggle');
      if (toggleBtn) toggleBtn.onclick = () => {
        const nextStatus = Number(c.active_yn) === 1 ? 0 : 1;
        db.update('customer', c._id, { active_yn: nextStatus });
        modalDirty = true;
        showToast(nextStatus === 1 ? 'Customer activated' : 'Customer deactivated');
        openCustomerDetailModal(c._id);
      };

      const receiptLines = [
        meta.business_name || 'K-Bill',
        `Customer: ${c.full_name} (${c.customer_code})`,
        `Balance Due: ${money(c.balance_amount)}`,
        `Date: ${new Date().toLocaleDateString()}`
      ];

      document.getElementById('cd-print').onclick = () => {
        const printers = bridge.listPairedPrinters();
        bridge.printThermalReceipt(printers[0]?.address || '', receiptLines.join('\n') + '\n\n');
        showToast('Print command sent');
      };
      document.getElementById('cd-wa').onclick = () => {
        bridge.shareWhatsApp(c.mobile1, receiptLines.join('\n'));
      };
      document.getElementById('cd-pdf').onclick = () => {
        bridge.sharePdfReceipt(`K-Bill_${c.customer_code}`, receiptLines);
      };

      const addSubBtn = document.getElementById('cd-add-sub');
      if (addSubBtn) addSubBtn.onclick = () => {
        const pid = Number(document.getElementById('cd-prod').value);
        const qty = Number(document.getElementById('cd-qty').value || 1);
        db.addSubscription(c._id, pid, qty);
        modalDirty = true;
        showToast('Subscription assigned');
        openCustomerDetailModal(c._id);
      };

      const stbBtn = document.getElementById('cd-save-stb');
      if (stbBtn) stbBtn.onclick = () => {
        const stbNo = document.getElementById('cd-stb').value.trim();
        if (stbNo) {
          db.addHardwareDetail({ customer_id: c._id, stb_no: stbNo });
          showToast('Hardware saved');
        }
      };

      const delBtn = document.getElementById('cd-del');
      if (delBtn) delBtn.onclick = () => {
        db.remove('customer', c._id);
        closeModal();
        showToast('Customer deleted');
        render();
      };
    });
  }

  function openCollectModal(customerId) {
    const c = db.list('customer').find(x => Number(x._id) === Number(customerId));
    if (!c) return;
    openModal(`Collect Payment — ${c.full_name}`, `
      <div class="field"><label>Amount Paid (₹)</label><input class="input" id="cp-amt" type="number" value="${Math.max(0, Number(c.balance_amount || 0))}" /></div>
      <div class="field"><label>Discount (₹)</label><input class="input" id="cp-disc" type="number" value="0" /></div>
      <div class="field"><label>Mode</label>
        <select id="cp-mode">
          <option value="1">Cash</option>
          <option value="2">UPI / Online</option>
          <option value="3">Cheque</option>
        </select>
      </div>
      <div class="field"><label>Comment</label><input class="input" id="cp-comment" placeholder="Optional note" /></div>
      <button class="btn btn-primary btn-block" id="cp-save">Record Payment</button>
    `, () => {
      document.getElementById('cp-save').onclick = () => {
        try {
          const res = db.recordPayment({
            customer_id: c._id,
            paid_amount: Number(document.getElementById('cp-amt').value || 0),
            discount: Number(document.getElementById('cp-disc').value || 0),
            mode: Number(document.getElementById('cp-mode').value || 1),
            comment: document.getElementById('cp-comment').value.trim()
          });
          closeModal();
          showToast(`Payment recorded. New balance: ${money(res.new_balance)}`);
          render();
        } catch (err) {
          showToast(err.message);
        }
      };
    });
  }

  function openQuickCollectModal() {
    const customers = db.list('customer');
    if (!customers.length) return showToast('Add a customer first');
    openModal('Select Customer', `
      <div class="list">
        ${customers.map(c => `
          <div class="list-item" data-id="${c._id}">
            <div class="list-item-main"><div class="list-item-title">${esc(c.full_name)}</div></div>
            <span class="badge">${money(c.balance_amount)}</span>
          </div>
        `).join('')}
      </div>
    `, (body) => {
      body.querySelectorAll('.list-item').forEach(el => {
        el.onclick = () => { closeModal(); openCollectModal(Number(el.dataset.id)); };
      });
    });
  }

  function openKhataModal(type) {
    const customers = db.list('customer');
    if (!customers.length) return showToast('Add a customer first');
    openModal(type === 1 ? 'Khata Credit (Udhar)' : 'Khata Payment (Jama)', `
      <div class="field"><label>Customer</label>
        <select id="kh-cust">${customers.map(c => `<option value="${c._id}">${esc(c.full_name)} (${money(c.balance_amount)})</option>`).join('')}</select>
      </div>
      <div class="field"><label>Amount (₹)</label><input class="input" id="kh-amt" type="number" /></div>
      <div class="field"><label>Item / Note</label><input class="input" id="kh-note" /></div>
      <button class="btn btn-primary btn-block" id="kh-save">Save Entry</button>
    `, () => {
      document.getElementById('kh-save').onclick = () => {
        try {
          db.addKhataEntry({
            customer_id: Number(document.getElementById('kh-cust').value),
            amount: Number(document.getElementById('kh-amt').value),
            type,
            comment: document.getElementById('kh-note').value.trim()
          });
          closeModal();
          showToast('Khata updated');
          render();
        } catch (err) {
          showToast(err.message);
        }
      };
    });
  }

  function openDailyDeliveryModal() {
    const customers = db.list('customer').filter(c => Number(c.active_yn) === 1);
    if (!customers.length) return showToast('Add customers first');
    openModal('Daily Delivery Log', `
      <div class="list">
        ${customers.map(c => `
          <div class="list-item">
            <div class="list-item-main">
              <div class="list-item-title">${esc(c.full_name)}</div>
              <div class="list-item-sub">Unbilled: ${money(c.unbilled_amount || 0)}</div>
            </div>
            <button class="btn btn-sm btn-primary btn-deliver" data-id="${c._id}">+1 Unit</button>
          </div>
        `).join('')}
      </div>
    `, (body) => {
      body.querySelectorAll('.btn-deliver').forEach(btn => {
        btn.onclick = () => {
          const cid = Number(btn.dataset.id);
          const c = db.list('customer').find(x => Number(x._id) === cid);
          const subs = db.list('subscription').filter(s => Number(s.customer_id) === cid);
          const unitRate = subs.length ? db.getProductRate(subs[0].product_id) : 30;
          db.update('customer', cid, { unbilled_amount: Number(c.unbilled_amount || 0) + unitRate });
          showToast(`Logged +1 (${money(unitRate)}) for ${c.full_name}`);
          openDailyDeliveryModal();
        };
      });
    });
  }

  function openAuthModal() {
    openModal('Server Login / Register', `
      <div class="field"><label>Email or Phone</label><input class="input" id="au-id" /></div>
      <div class="field"><label>Password</label><input class="input" id="au-pw" type="password" /></div>
      <div class="row">
        <button class="btn btn-primary" style="flex:1" id="au-login">Login</button>
        <button class="btn" style="flex:1" id="au-reg">Register Owner</button>
      </div>
    `, () => {
      document.getElementById('au-login').onclick = async () => {
        try {
          await sync.login({
            identifier: document.getElementById('au-id').value.trim(),
            password: document.getElementById('au-pw').value
          });
          closeModal();
          showToast('Logged in');
          render();
        } catch (err) {
          showToast(err.message);
        }
      };
      document.getElementById('au-reg').onclick = async () => {
        const meta = db.getMeta();
        const idVal = document.getElementById('au-id').value.trim();
        try {
          await sync.register({
            email: idVal.includes('@') ? idVal : undefined,
            phone: idVal.includes('@') ? undefined : idVal,
            password: document.getElementById('au-pw').value,
            business_name: meta.business_name || 'K-Bill Business',
            business_type: meta.business_type || 'shopkeeper'
          });
          closeModal();
          showToast('Registered & logged in');
          render();
        } catch (err) {
          showToast(err.message);
        }
      };
    });
  }

  async function openAgentsModal() {
    let agents = [];
    try {
      agents = await sync.listAgents();
    } catch (err) {
      return showToast(err.message);
    }

    openModal('Collection Agents & 18 RBAC Flags', `
      <div class="card" style="margin-bottom:12px">
        <div class="card-title">Add Collection Agent</div>
        <div class="field"><label>Agent Name</label><input class="input" id="ag-name" /></div>
        <div class="field"><label>Phone</label><input class="input" id="ag-phone" /></div>
        <div class="field"><label>Password</label><input class="input" id="ag-pw" type="password" /></div>
        <button class="btn btn-primary btn-sm" id="ag-create">Create Agent</button>
      </div>
      <div class="list" id="ag-list">
        ${agents.map(a => `
          <div class="card">
            <strong>${esc(a.business_name)} (${esc(a.phone || a.email)})</strong>
            <div class="grid-2" style="margin-top:8px">
              ${roles.RBAC_KEYS.map(k => `
                <label style="font-size:11px;display:flex;align-items:center;gap:6px">
                  <input type="checkbox" class="ag-perm" data-aid="${a.id}" data-key="${k}" ${a.rbac[k] ? 'checked' : ''} />
                  <span>${esc(k)}</span>
                </label>
              `).join('')}
            </div>
          </div>
        `).join('') || '<div style="color:var(--muted)">No agents yet.</div>'}
      </div>
    `, (body) => {
      document.getElementById('ag-create').onclick = async () => {
        try {
          await sync.createAgent({
            agent_name: document.getElementById('ag-name').value.trim(),
            phone: document.getElementById('ag-phone').value.trim(),
            password: document.getElementById('ag-pw').value
          });
          showToast('Agent created');
          openAgentsModal();
        } catch (err) {
          showToast(err.message);
        }
      };
      body.querySelectorAll('.ag-perm').forEach(cb => {
        cb.onchange = async () => {
          try {
            await sync.updateAgentPermissions(Number(cb.dataset.aid), { [cb.dataset.key]: cb.checked });
            showToast('Permission updated');
          } catch (err) {
            showToast(err.message);
          }
        };
      });
    });
  }

  async function runSync() {
    try {
      const res = await sync.syncNow();
      showToast(`Synced: ↑${res.pushed} ↓${res.pulled} (v${res.server_version})`);
      render();
    } catch (err) {
      showToast(err.message);
    }
  }

  function supportsProductsTab(meta) {
    const archetype = roles.getArchetype(meta.business_type, meta.role_name);
    return archetype !== 'khata' && archetype !== 'agent';
  }

  function updateBottomNav(meta) {
    const showProducts = supportsProductsTab(meta);
    if (!showProducts && currentTab === 'products') {
      currentTab = 'dashboard';
    }
    const labels = {
      dashboard: t('dashboard', 'Dashboard'),
      customers: t('customer', 'Customers'),
      products: t('product', 'Products'),
      reports: t('reports', 'Reports'),
      settings: t('settings', 'Settings')
    };
    navEl.querySelectorAll('.nav-btn').forEach(btn => {
      const tab = btn.dataset.tab;
      if (labels[tab]) btn.textContent = labels[tab];
      btn.classList.toggle('hidden', tab === 'products' && !showProducts);
      btn.classList.toggle('active', tab === currentTab);
    });
  }

  function render() {
    updateHeader();
    const meta = db.getMeta();
    if (!meta.business_name) return renderOnboarding();
    if ((meta.pin_hash || meta.biometric_enabled) && !unlocked) return renderLockScreen();

    navEl.classList.remove('hidden');
    updateBottomNav(meta);

    if (currentTab === 'dashboard') renderDashboard();
    else if (currentTab === 'customers') renderCustomers();
    else if (currentTab === 'products') renderProducts();
    else if (currentTab === 'reports') renderReports();
    else if (currentTab === 'settings') renderSettings();
  }

  navEl.querySelectorAll('.nav-btn').forEach(btn => {
    btn.onclick = () => {
      currentTab = btn.dataset.tab;
      render();
    };
  });

  document.getElementById('btn-sync-now').onclick = () => runSync();
  document.getElementById('btn-scan-qr').onclick = async () => {
    const text = await bridge.scanQrCode();
    if (text) {
      searchQuery = text.replace(/^KBILL:/, '').split(':')[0];
      currentTab = 'customers';
      render();
      showToast(`QR: ${text}`);
    } else {
      showToast('QR scanner available on Android');
    }
  };

  (async function init() {
    const meta = db.getMeta();
    await i18n.load(meta.language || 'en');
    if (!meta.pin_hash && !meta.biometric_enabled) unlocked = true;
    render();
  })();
})();

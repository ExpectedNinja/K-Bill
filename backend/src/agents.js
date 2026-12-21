const express = require('express');
const bcrypt = require('bcryptjs');
const { authMiddleware } = require('./auth');
const { RBAC_KEYS, defaultAgentPermissions } = require('./rbac');

function createAgentsRouter(db) {
  const router = express.Router();
  router.use(authMiddleware(db));

  router.get('/', (req, res) => {
    if (req.user.role_name !== 'owner') {
      return res.status(403).json({ error: 'Owner access required' });
    }
    const rows = db.prepare(`
      SELECT id, email, phone, business_name, business_type, role_name, rbac_json, created_at
      FROM users WHERE parent_user_id = ?
    `).all(req.user.id);
    res.json({
      agents: rows.map(r => ({ ...r, rbac: JSON.parse(r.rbac_json) }))
    });
  });

  router.post('/', (req, res) => {
    if (req.user.role_name !== 'owner') {
      return res.status(403).json({ error: 'Owner access required' });
    }
    const { email, phone, password, agent_name, rbac } = req.body || {};
    if (!password || (!email && !phone)) {
      return res.status(400).json({ error: 'password and email or phone are required' });
    }
    const existing = email
      ? db.prepare('SELECT id FROM users WHERE email = ?').get(email)
      : db.prepare('SELECT id FROM users WHERE phone = ?').get(phone);
    if (existing) return res.status(409).json({ error: 'Agent account already exists' });

    const now = new Date().toISOString();
    const hash = bcrypt.hashSync(password, 10);
    const perms = defaultAgentPermissions(rbac || {});
    const info = db.prepare(`
      INSERT INTO users (email, phone, password_hash, business_name, business_type, role_name, parent_user_id, rbac_json, created_at, updated_at)
      VALUES (?, ?, ?, ?, ?, 'collection_agent', ?, ?, ?, ?)
    `).run(email || null, phone || null, hash, agent_name || req.user.business_name, req.user.business_type, req.user.id, JSON.stringify(perms), now, now);

    const agent = db.prepare('SELECT id, email, phone, business_name, business_type, role_name, rbac_json, created_at FROM users WHERE id = ?').get(info.lastInsertRowid);
    res.status(201).json({ agent: { ...agent, rbac: JSON.parse(agent.rbac_json) } });
  });

  router.put('/:id/permissions', (req, res) => {
    if (req.user.role_name !== 'owner') {
      return res.status(403).json({ error: 'Owner access required' });
    }
    const agent = db.prepare('SELECT * FROM users WHERE id = ? AND parent_user_id = ?').get(Number(req.params.id), req.user.id);
    if (!agent) return res.status(404).json({ error: 'Agent not found' });

    const current = JSON.parse(agent.rbac_json);
    const updates = req.body?.rbac || req.body || {};
    for (const k of RBAC_KEYS) {
      if (typeof updates[k] === 'boolean') current[k] = updates[k];
    }
    const now = new Date().toISOString();
    db.prepare('UPDATE users SET rbac_json = ?, updated_at = ? WHERE id = ?').run(JSON.stringify(current), now, agent.id);
    res.json({ id: agent.id, rbac: current });
  });

  return router;
}

module.exports = { createAgentsRouter };

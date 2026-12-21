const express = require('express');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const { ownerPermissions } = require('./rbac');

const JWT_SECRET = process.env.KBILL_JWT_SECRET || 'kbill-dev-secret-change-in-prod';

function signUser(user) {
  return jwt.sign(
    {
      sub: user.id,
      role_name: user.role_name,
      owner_id: user.parent_user_id || user.id
    },
    JWT_SECRET,
    { expiresIn: '30d' }
  );
}

function authMiddleware(db) {
  return (req, res, next) => {
    const hdr = req.headers.authorization || '';
    const token = hdr.startsWith('Bearer ') ? hdr.slice(7) : null;
    if (!token) return res.status(401).json({ error: 'Missing authorization token' });
    try {
      const payload = jwt.verify(token, JWT_SECRET);
      const user = db.prepare('SELECT id, email, phone, business_name, business_type, role_name, parent_user_id, rbac_json FROM users WHERE id = ?').get(payload.sub);
      if (!user) return res.status(401).json({ error: 'User not found' });
      user.rbac = JSON.parse(user.rbac_json);
      user.owner_id = user.parent_user_id || user.id;
      req.user = user;
      next();
    } catch {
      return res.status(401).json({ error: 'Invalid or expired token' });
    }
  };
}

function createAuthRouter(db) {
  const router = express.Router();

  router.post('/register', (req, res) => {
    const { email, phone, password, business_name, business_type } = req.body || {};
    if (!password || (!email && !phone) || !business_name) {
      return res.status(400).json({ error: 'business_name, password, and email or phone are required' });
    }
    const existing = email
      ? db.prepare('SELECT id FROM users WHERE email = ?').get(email)
      : db.prepare('SELECT id FROM users WHERE phone = ?').get(phone);
    if (existing) {
      return res.status(409).json({ error: 'Account already exists' });
    }
    const now = new Date().toISOString();
    const hash = bcrypt.hashSync(password, 10);
    const rbacJson = JSON.stringify(ownerPermissions());
    const info = db.prepare(`
      INSERT INTO users (email, phone, password_hash, business_name, business_type, role_name, parent_user_id, rbac_json, created_at, updated_at)
      VALUES (?, ?, ?, ?, ?, 'owner', NULL, ?, ?, ?)
    `).run(email || null, phone || null, hash, business_name, business_type || 'shopkeeper', rbacJson, now, now);

    const user = db.prepare('SELECT id, email, phone, business_name, business_type, role_name, parent_user_id, rbac_json FROM users WHERE id = ?').get(info.lastInsertRowid);
    const token = signUser(user);
    res.status(201).json({
      token,
      user: { ...user, rbac: JSON.parse(user.rbac_json) }
    });
  });

  router.post('/login', (req, res) => {
    const { identifier, email, phone, password } = req.body || {};
    const idVal = identifier || email || phone;
    if (!idVal || !password) {
      return res.status(400).json({ error: 'identifier/email/phone and password are required' });
    }
    const user = db.prepare('SELECT * FROM users WHERE email = ? OR phone = ?').get(idVal, idVal);
    if (!user || !bcrypt.compareSync(password, user.password_hash)) {
      return res.status(401).json({ error: 'Invalid credentials' });
    }
    const token = signUser(user);
    res.json({
      token,
      user: {
        id: user.id,
        email: user.email,
        phone: user.phone,
        business_name: user.business_name,
        business_type: user.business_type,
        role_name: user.role_name,
        parent_user_id: user.parent_user_id,
        rbac: JSON.parse(user.rbac_json)
      }
    });
  });

  router.get('/me', authMiddleware(db), (req, res) => {
    res.json({ user: req.user });
  });

  return router;
}

module.exports = { createAuthRouter, authMiddleware };

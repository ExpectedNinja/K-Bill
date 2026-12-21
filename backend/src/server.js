const express = require('express');
const cors = require('cors');
const { initDb } = require('./db');
const { createAuthRouter } = require('./auth');
const { createSyncRouter } = require('./sync');
const { createAgentsRouter } = require('./agents');

function createApp(dbPath) {
  const db = initDb(dbPath);
  const app = express();
  app.use(cors());
  app.use(express.json({ limit: '10mb' }));

  app.get('/api/health', (_req, res) => {
    res.json({ status: 'ok', service: 'k-bill-sync' });
  });

  app.use('/api/auth', createAuthRouter(db));
  app.use('/api/sync', createSyncRouter(db));
  app.use('/api/agents', createAgentsRouter(db));

  return { app, db };
}

if (require.main === module) {
  const port = Number(process.env.PORT || 3420);
  const { app } = createApp();
  app.listen(port, () => {
    console.log(`K-Bill sync backend listening on http://localhost:${port}`);
  });
}

module.exports = { createApp };

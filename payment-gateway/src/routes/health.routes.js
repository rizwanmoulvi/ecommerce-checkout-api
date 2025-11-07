const express = require('express');
const router = express.Router();

router.get('/', (req, res) => {
  res.json({
    status: 'healthy',
    service: 'payment-gateway',
    timestamp: new Date().toISOString(),
    uptime: process.uptime()
  });
});

router.get('/ready', (req, res) => {
  // Add checks for dependencies (Redis, Kafka, etc.)
  res.json({ ready: true });
});

module.exports = router;

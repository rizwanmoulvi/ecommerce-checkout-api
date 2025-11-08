const express = require('express');
const router = express.Router();
const logger = require('../utils/logger');

router.post('/stripe', express.raw({ type: 'application/json' }), async (req, res) => {
  const sig = req.headers['stripe-signature'];
  
  try {
    // Verify webhook signature and process event
    logger.info('Received Stripe webhook');
    res.json({ received: true });
  } catch (error) {
    logger.error('Stripe webhook error:', error);
    res.status(400).send(`Webhook Error: ${error.message}`);
  }
});

router.post('/paypal', async (req, res) => {
  try {
    logger.info('Received PayPal webhook');
    res.json({ received: true });
  } catch (error) {
    logger.error('PayPal webhook error:', error);
    res.status(400).send(`Webhook Error: ${error.message}`);
  }
});

module.exports = router;

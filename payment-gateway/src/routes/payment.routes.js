const express = require('express');
const { body, validationResult } = require('express-validator');
const stripeService = require('../services/stripe.service');
const paypalService = require('../services/paypal.service');
const logger = require('../utils/logger');

const router = express.Router();

/**
 * @swagger
 * /api/payments/process:
 *   post:
 *     summary: Process payment
 *     description: Create payment intent with Stripe or PayPal
 *     tags: [Payments]
 *     requestBody:
 *       required: true
 *       content:
 *         application/json:
 *           schema:
 *             type: object
 *             required:
 *               - orderId
 *               - amount
 *               - currency
 *               - paymentMethod
 *             properties:
 *               orderId:
 *                 type: string
 *               amount:
 *                 type: number
 *               currency:
 *                 type: string
 *               paymentMethod:
 *                 type: string
 *                 enum: [stripe, paypal]
 *               customerId:
 *                 type: string
 *               description:
 *                 type: string
 *     responses:
 *       200:
 *         description: Payment processed successfully
 *       400:
 *         description: Invalid request
 *       500:
 *         description: Server error
 */
router.post('/process',
  [
    body('orderId').notEmpty().withMessage('Order ID is required'),
    body('amount').isFloat({ min: 0.01 }).withMessage('Amount must be positive'),
    body('currency').isLength({ min: 3, max: 3 }).withMessage('Invalid currency code'),
    body('paymentMethod').isIn(['stripe', 'paypal', 'card']).withMessage('Invalid payment method')
  ],
  async (req, res, next) => {
    try {
      const errors = validationResult(req);
      if (!errors.isEmpty()) {
        return res.status(400).json({ success: false, errors: errors.array() });
      }

      const { orderId, amount, currency, paymentMethod, customerId, description } = req.body;

      logger.info('Processing payment', { orderId, paymentMethod, amount });

      let result;
      
      if (paymentMethod === 'stripe' || paymentMethod === 'card') {
        result = await stripeService.createPaymentIntent({
          orderId,
          amount,
          currency,
          customerId,
          description
        });
      } else if (paymentMethod === 'paypal') {
        result = await paypalService.createOrder({
          orderId,
          amount,
          currency,
          description
        });
      }

      res.json(result);
    } catch (error) {
      next(error);
    }
  }
);

/**
 * @swagger
 * /api/payments/confirm:
 *   post:
 *     summary: Confirm payment
 *     description: Confirm payment intent
 *     tags: [Payments]
 */
router.post('/confirm',
  [body('paymentIntentId').notEmpty()],
  async (req, res, next) => {
    try {
      const { paymentIntentId, provider } = req.body;
      
      let result;
      if (provider === 'paypal') {
        result = await paypalService.captureOrder(paymentIntentId);
      } else {
        result = await stripeService.confirmPayment(paymentIntentId);
      }

      res.json(result);
    } catch (error) {
      next(error);
    }
  }
);

/**
 * @swagger
 * /api/payments/refund:
 *   post:
 *     summary: Refund payment
 *     description: Process refund for a payment
 *     tags: [Payments]
 */
router.post('/refund',
  [body('paymentIntentId').notEmpty()],
  async (req, res, next) => {
    try {
      const { paymentIntentId, amount, provider } = req.body;
      
      let result;
      if (provider === 'paypal') {
        result = await paypalService.refundCapture(paymentIntentId, amount);
      } else {
        result = await stripeService.refundPayment(paymentIntentId, amount);
      }

      res.json(result);
    } catch (error) {
      next(error);
    }
  }
);

/**
 * @swagger
 * /api/payments/status/{paymentIntentId}:
 *   get:
 *     summary: Get payment status
 *     description: Retrieve payment status
 *     tags: [Payments]
 */
router.get('/status/:paymentIntentId', async (req, res, next) => {
  try {
    const { paymentIntentId } = req.params;
    const { provider } = req.query;
    
    let result;
    if (provider === 'paypal') {
      result = await paypalService.getOrderDetails(paymentIntentId);
    } else {
      result = await stripeService.getPaymentStatus(paymentIntentId);
    }

    res.json(result);
  } catch (error) {
    next(error);
  }
});

module.exports = router;

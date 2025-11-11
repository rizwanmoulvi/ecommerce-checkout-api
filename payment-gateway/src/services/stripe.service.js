const Stripe = require('stripe');
const logger = require('../utils/logger');
const { cacheGet, cacheSet } = require('../utils/cache');
const { publishPaymentEvent } = require('../utils/kafka');
const { paymentCounter, paymentDuration } = require('../utils/metrics');

const stripe = new Stripe(process.env.STRIPE_SECRET_KEY);

class StripePaymentService {
  async createPaymentIntent(paymentData) {
    const end = paymentDuration.startTimer();
    
    try {
      logger.info('Creating Stripe payment intent', { orderId: paymentData.orderId });
      
      // Check cache first
      const cacheKey = `payment:${paymentData.orderId}`;
      const cached = await cacheGet(cacheKey);
      if (cached) {
        logger.info('Returning cached payment intent');
        return JSON.parse(cached);
      }

      const paymentIntent = await stripe.paymentIntents.create({
        amount: Math.round(paymentData.amount * 100), // Convert to cents
        currency: paymentData.currency.toLowerCase(),
        payment_method_types: ['card'],
        metadata: {
          orderId: paymentData.orderId,
          customerId: paymentData.customerId
        },
        description: paymentData.description
      });

      const result = {
        paymentIntentId: paymentIntent.id,
        clientSecret: paymentIntent.client_secret,
        status: paymentIntent.status,
        success: true
      };

      // Cache for 15 minutes
      await cacheSet(cacheKey, JSON.stringify(result), 900);

      // Publish to Kafka
      await publishPaymentEvent({
        eventType: 'PAYMENT_INTENT_CREATED',
        orderId: paymentData.orderId,
        paymentIntentId: paymentIntent.id,
        amount: paymentData.amount,
        currency: paymentData.currency,
        timestamp: new Date().toISOString()
      });

      paymentCounter.inc({ provider: 'stripe', status: 'success' });
      end({ provider: 'stripe', status: 'success' });

      logger.info('Stripe payment intent created', { 
        paymentIntentId: paymentIntent.id,
        orderId: paymentData.orderId 
      });

      return result;

    } catch (error) {
      paymentCounter.inc({ provider: 'stripe', status: 'error' });
      end({ provider: 'stripe', status: 'error' });
      
      logger.error('Stripe payment error:', error);
      throw new Error(`Stripe payment failed: ${error.message}`);
    }
  }

  async confirmPayment(paymentIntentId) {
    try {
      const paymentIntent = await stripe.paymentIntents.confirm(paymentIntentId);
      
      await publishPaymentEvent({
        eventType: 'PAYMENT_CONFIRMED',
        paymentIntentId: paymentIntent.id,
        status: paymentIntent.status,
        timestamp: new Date().toISOString()
      });

      return {
        success: paymentIntent.status === 'succeeded',
        status: paymentIntent.status,
        message: paymentIntent.status === 'succeeded' ? 'Payment confirmed' : 'Payment pending'
      };
    } catch (error) {
      logger.error('Payment confirmation error:', error);
      throw error;
    }
  }

  async refundPayment(paymentIntentId, amount) {
    try {
      const refund = await stripe.refunds.create({
        payment_intent: paymentIntentId,
        amount: amount ? Math.round(amount * 100) : undefined
      });

      await publishPaymentEvent({
        eventType: 'PAYMENT_REFUNDED',
        paymentIntentId,
        refundId: refund.id,
        amount: refund.amount / 100,
        timestamp: new Date().toISOString()
      });

      return {
        success: true,
        refundId: refund.id,
        status: refund.status
      };
    } catch (error) {
      logger.error('Refund error:', error);
      throw error;
    }
  }

  async getPaymentStatus(paymentIntentId) {
    try {
      const paymentIntent = await stripe.paymentIntents.retrieve(paymentIntentId);
      return {
        status: paymentIntent.status,
        amount: paymentIntent.amount / 100,
        currency: paymentIntent.currency
      };
    } catch (error) {
      logger.error('Get payment status error:', error);
      throw error;
    }
  }
}

module.exports = new StripePaymentService();

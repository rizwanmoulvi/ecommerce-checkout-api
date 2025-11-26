const stripeService = require('../src/services/stripe.service');
const paypalService = require('../src/services/paypal.service');
const cache = require('../src/utils/cache');
const kafka = require('../src/utils/kafka');

jest.mock('../src/utils/cache');
jest.mock('../src/utils/kafka');
jest.mock('stripe');

describe('Stripe Service', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  describe('createPaymentIntent', () => {
    it('should create payment intent successfully', async () => {
      const mockRequest = {
        amount: 100.00,
        currency: 'usd',
        orderId: 'order-123'
      };

      cache.get.mockResolvedValue(null);
      cache.set.mockResolvedValue('OK');

      const result = await stripeService.createPaymentIntent(mockRequest);

      expect(result).toBeDefined();
      expect(result.clientSecret).toBeDefined();
      expect(cache.set).toHaveBeenCalled();
    });

    it('should return cached payment intent if exists', async () => {
      const mockCached = { clientSecret: 'cached_secret' };
      cache.get.mockResolvedValue(JSON.stringify(mockCached));

      const result = await stripeService.createPaymentIntent({
        orderId: 'order-123'
      });

      expect(result).toEqual(mockCached);
      expect(cache.set).not.toHaveBeenCalled();
    });

    it('should handle errors gracefully', async () => {
      cache.get.mockRejectedValue(new Error('Cache error'));

      await expect(
        stripeService.createPaymentIntent({ amount: 100 })
      ).rejects.toThrow();
    });
  });

  describe('confirmPayment', () => {
    it('should confirm payment successfully', async () => {
      const result = await stripeService.confirmPayment('pi_123');

      expect(result).toBeDefined();
      expect(result.status).toBe('succeeded');
      expect(kafka.publishPaymentEvent).toHaveBeenCalled();
    });

    it('should handle payment confirmation failure', async () => {
      await expect(
        stripeService.confirmPayment('invalid_pi')
      ).rejects.toThrow();
    });
  });

  describe('refundPayment', () => {
    it('should process refund successfully', async () => {
      const result = await stripeService.refundPayment('ch_123', 50.00);

      expect(result).toBeDefined();
      expect(result.status).toBe('succeeded');
      expect(kafka.publishPaymentEvent).toHaveBeenCalledWith(
        expect.objectContaining({
          status: 'refunded'
        })
      );
    });
  });
});

describe('PayPal Service', () => {
  describe('createOrder', () => {
    it('should create PayPal order successfully', async () => {
      const mockRequest = {
        amount: 100.00,
        currency: 'USD',
        orderId: 'order-123'
      };

      const result = await paypalService.createOrder(mockRequest);

      expect(result).toBeDefined();
      expect(result.id).toBeDefined();
      expect(result.links).toBeDefined();
    });

    it('should handle order creation failure', async () => {
      await expect(
        paypalService.createOrder({ amount: -100 })
      ).rejects.toThrow();
    });
  });

  describe('captureOrder', () => {
    it('should capture order successfully', async () => {
      const result = await paypalService.captureOrder('ORDER-123');

      expect(result).toBeDefined();
      expect(result.status).toBe('COMPLETED');
      expect(kafka.publishPaymentEvent).toHaveBeenCalled();
    });
  });

  describe('refundOrder', () => {
    it('should process PayPal refund successfully', async () => {
      const result = await paypalService.refundOrder('CAPTURE-123', 50.00);

      expect(result).toBeDefined();
      expect(result.status).toBe('COMPLETED');
    });
  });
});

describe('Payment Routes', () => {
  const request = require('supertest');
  const app = require('../src/index');

  describe('POST /api/payments/process', () => {
    it('should process payment with Stripe', async () => {
      const response = await request(app)
        .post('/api/payments/process')
        .send({
          provider: 'stripe',
          amount: 100.00,
          currency: 'usd',
          orderId: 'order-123'
        });

      expect(response.status).toBe(200);
      expect(response.body.paymentIntentId).toBeDefined();
    });

    it('should process payment with PayPal', async () => {
      const response = await request(app)
        .post('/api/payments/process')
        .send({
          provider: 'paypal',
          amount: 100.00,
          currency: 'USD',
          orderId: 'order-123'
        });

      expect(response.status).toBe(200);
      expect(response.body.orderId).toBeDefined();
    });

    it('should validate required fields', async () => {
      const response = await request(app)
        .post('/api/payments/process')
        .send({
          provider: 'stripe'
        });

      expect(response.status).toBe(400);
      expect(response.body.errors).toBeDefined();
    });

    it('should reject unsupported provider', async () => {
      const response = await request(app)
        .post('/api/payments/process')
        .send({
          provider: 'unsupported',
          amount: 100.00
        });

      expect(response.status).toBe(400);
    });
  });

  describe('POST /api/payments/confirm', () => {
    it('should confirm Stripe payment', async () => {
      const response = await request(app)
        .post('/api/payments/confirm')
        .send({
          provider: 'stripe',
          paymentIntentId: 'pi_123'
        });

      expect(response.status).toBe(200);
      expect(response.body.status).toBe('succeeded');
    });
  });

  describe('POST /api/payments/refund', () => {
    it('should process refund successfully', async () => {
      const response = await request(app)
        .post('/api/payments/refund')
        .send({
          provider: 'stripe',
          paymentId: 'ch_123',
          amount: 50.00
        });

      expect(response.status).toBe(200);
      expect(response.body.status).toBe('succeeded');
    });
  });

  describe('GET /api/health', () => {
    it('should return healthy status', async () => {
      const response = await request(app)
        .get('/api/health');

      expect(response.status).toBe(200);
      expect(response.body.status).toBe('healthy');
    });
  });
});

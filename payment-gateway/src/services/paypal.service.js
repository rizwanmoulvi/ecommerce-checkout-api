const paypal = require('@paypal/checkout-server-sdk');
const logger = require('../utils/logger');
const { publishPaymentEvent } = require('../utils/kafka');
const { paymentCounter, paymentDuration } = require('../utils/metrics');

// PayPal environment setup
function environment() {
  const clientId = process.env.PAYPAL_CLIENT_ID;
  const clientSecret = process.env.PAYPAL_CLIENT_SECRET;

  return process.env.PAYPAL_MODE === 'production'
    ? new paypal.core.LiveEnvironment(clientId, clientSecret)
    : new paypal.core.SandboxEnvironment(clientId, clientSecret);
}

const client = new paypal.core.PayPalHttpClient(environment());

class PayPalPaymentService {
  async createOrder(paymentData) {
    const end = paymentDuration.startTimer();
    
    try {
      logger.info('Creating PayPal order', { orderId: paymentData.orderId });

      const request = new paypal.orders.OrdersCreateRequest();
      request.prefer("return=representation");
      request.requestBody({
        intent: 'CAPTURE',
        purchase_units: [{
          amount: {
            currency_code: paymentData.currency.toUpperCase(),
            value: paymentData.amount.toFixed(2)
          },
          description: paymentData.description,
          custom_id: paymentData.orderId
        }],
        application_context: {
          brand_name: 'E-Commerce Checkout',
          landing_page: 'NO_PREFERENCE',
          user_action: 'PAY_NOW',
          return_url: 'https://example.com/return',
          cancel_url: 'https://example.com/cancel'
        }
      });

      const order = await client.execute(request);

      const result = {
        paymentIntentId: order.result.id,
        status: order.result.status,
        success: true,
        approveUrl: order.result.links.find(link => link.rel === 'approve')?.href
      };

      await publishPaymentEvent({
        eventType: 'PAYPAL_ORDER_CREATED',
        orderId: paymentData.orderId,
        paypalOrderId: order.result.id,
        amount: paymentData.amount,
        currency: paymentData.currency,
        timestamp: new Date().toISOString()
      });

      paymentCounter.inc({ provider: 'paypal', status: 'success' });
      end({ provider: 'paypal', status: 'success' });

      logger.info('PayPal order created', { 
        paypalOrderId: order.result.id,
        orderId: paymentData.orderId 
      });

      return result;

    } catch (error) {
      paymentCounter.inc({ provider: 'paypal', status: 'error' });
      end({ provider: 'paypal', status: 'error' });
      
      logger.error('PayPal payment error:', error);
      throw new Error(`PayPal payment failed: ${error.message}`);
    }
  }

  async captureOrder(orderId) {
    try {
      const request = new paypal.orders.OrdersCaptureRequest(orderId);
      request.requestBody({});

      const capture = await client.execute(request);

      await publishPaymentEvent({
        eventType: 'PAYPAL_ORDER_CAPTURED',
        paypalOrderId: orderId,
        status: capture.result.status,
        timestamp: new Date().toISOString()
      });

      return {
        success: capture.result.status === 'COMPLETED',
        status: capture.result.status,
        captureId: capture.result.purchase_units[0]?.payments?.captures[0]?.id
      };
    } catch (error) {
      logger.error('PayPal capture error:', error);
      throw error;
    }
  }

  async refundCapture(captureId, amount) {
    try {
      const request = new paypal.payments.CapturesRefundRequest(captureId);
      request.requestBody({
        amount: amount ? {
          value: amount.toFixed(2),
          currency_code: 'USD'
        } : undefined
      });

      const refund = await client.execute(request);

      await publishPaymentEvent({
        eventType: 'PAYPAL_REFUND_PROCESSED',
        captureId,
        refundId: refund.result.id,
        timestamp: new Date().toISOString()
      });

      return {
        success: true,
        refundId: refund.result.id,
        status: refund.result.status
      };
    } catch (error) {
      logger.error('PayPal refund error:', error);
      throw error;
    }
  }

  async getOrderDetails(orderId) {
    try {
      const request = new paypal.orders.OrdersGetRequest(orderId);
      const order = await client.execute(request);

      return {
        status: order.result.status,
        amount: order.result.purchase_units[0]?.amount?.value,
        currency: order.result.purchase_units[0]?.amount?.currency_code
      };
    } catch (error) {
      logger.error('Get PayPal order details error:', error);
      throw error;
    }
  }
}

module.exports = new PayPalPaymentService();

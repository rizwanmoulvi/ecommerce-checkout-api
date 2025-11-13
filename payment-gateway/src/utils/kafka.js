const { Kafka } = require('kafkajs');
const logger = require('./logger');

const kafka = new Kafka({
  clientId: process.env.KAFKA_CLIENT_ID || 'payment-gateway',
  brokers: (process.env.KAFKA_BROKERS || 'localhost:9092').split(',')
});

const producer = kafka.producer();
let isConnected = false;

async function connectProducer() {
  if (!isConnected) {
    await producer.connect();
    isConnected = true;
    logger.info('Kafka producer connected');
  }
}

async function publishPaymentEvent(event) {
  try {
    await connectProducer();
    
    await producer.send({
      topic: 'payment-events',
      messages: [{
        key: event.orderId || event.paymentIntentId,
        value: JSON.stringify(event),
        timestamp: Date.now().toString()
      }]
    });

    logger.info('Published payment event', { eventType: event.eventType });
  } catch (error) {
    logger.error('Kafka publish error:', error);
  }
}

async function disconnectProducer() {
  if (isConnected) {
    await producer.disconnect();
    isConnected = false;
  }
}

process.on('SIGINT', disconnectProducer);
process.on('SIGTERM', disconnectProducer);

module.exports = { publishPaymentEvent, disconnectProducer };

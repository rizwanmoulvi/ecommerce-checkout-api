const promClient = require('prom-client');

// Create a Registry to register metrics
const register = new promClient.Registry();

// Add default metrics
promClient.collectDefaultMetrics({ register });

// Custom metrics
const paymentCounter = new promClient.Counter({
  name: 'payment_gateway_payments_total',
  help: 'Total number of payment requests',
  labelNames: ['provider', 'status'],
  registers: [register]
});

const paymentDuration = new promClient.Histogram({
  name: 'payment_gateway_payment_duration_seconds',
  help: 'Payment processing duration',
  labelNames: ['provider', 'status'],
  buckets: [0.1, 0.5, 1, 2, 5],
  registers: [register]
});

const httpRequestDuration = new promClient.Histogram({
  name: 'http_request_duration_seconds',
  help: 'HTTP request duration',
  labelNames: ['method', 'route', 'status'],
  buckets: [0.1, 0.3, 0.5, 0.7, 1, 3, 5],
  registers: [register]
});

function setupMetrics(app) {
  // Metrics endpoint
  app.get('/metrics', async (req, res) => {
    res.set('Content-Type', register.contentType);
    res.end(await register.metrics());
  });

  // Request duration middleware
  app.use((req, res, next) => {
    const start = Date.now();
    
    res.on('finish', () => {
      const duration = (Date.now() - start) / 1000;
      httpRequestDuration
        .labels(req.method, req.route?.path || req.path, res.statusCode)
        .observe(duration);
    });
    
    next();
  });
}

module.exports = {
  setupMetrics,
  paymentCounter,
  paymentDuration,
  httpRequestDuration,
  register
};

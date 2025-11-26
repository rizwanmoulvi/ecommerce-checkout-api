const autocannon = require('autocannon');

// Configuration
const CHECKOUT_URL = process.env.CHECKOUT_URL || 'http://localhost:8080';
const PAYMENT_URL = process.env.PAYMENT_URL || 'http://localhost:3000';
const DURATION = parseInt(process.env.DURATION) || 30;
const CONNECTIONS = parseInt(process.env.CONNECTIONS) || 100;

// Test data
const checkoutPayload = {
  userId: 'perf-test-user',
  items: [
    {
      productId: 'prod-123',
      quantity: 2,
      price: 29.99
    }
  ],
  shippingAddress: {
    street: '123 Test St',
    city: 'San Francisco',
    state: 'CA',
    zipCode: '94102',
    country: 'US'
  },
  paymentMethod: 'stripe'
};

const paymentPayload = {
  provider: 'stripe',
  amount: 100.00,
  currency: 'usd',
  orderId: 'perf-test-order'
};

// Test checkout endpoint
async function testCheckout() {
  console.log('Testing Checkout Service...');
  
  const result = await autocannon({
    url: `${CHECKOUT_URL}/api/checkout/process`,
    connections: CONNECTIONS,
    duration: DURATION,
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(checkoutPayload)
  });

  console.log('\nCheckout Service Results:');
  console.log(`  Requests: ${result.requests.total}`);
  console.log(`  Throughput: ${result.throughput.mean} req/sec`);
  console.log(`  Latency P50: ${result.latency.p50}ms`);
  console.log(`  Latency P95: ${result.latency.p95}ms`);
  console.log(`  Latency P99: ${result.latency.p99}ms`);
  console.log(`  Errors: ${result.errors}`);
  console.log(`  Timeouts: ${result.timeouts}`);

  return result;
}

// Test payment endpoint
async function testPayment() {
  console.log('\nTesting Payment Gateway...');
  
  const result = await autocannon({
    url: `${PAYMENT_URL}/api/payments/process`,
    connections: CONNECTIONS,
    duration: DURATION,
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(paymentPayload)
  });

  console.log('\nPayment Gateway Results:');
  console.log(`  Requests: ${result.requests.total}`);
  console.log(`  Throughput: ${result.throughput.mean} req/sec`);
  console.log(`  Latency P50: ${result.latency.p50}ms`);
  console.log(`  Latency P95: ${result.latency.p95}ms`);
  console.log(`  Latency P99: ${result.latency.p99}ms`);
  console.log(`  Errors: ${result.errors}`);
  console.log(`  Timeouts: ${result.timeouts}`);

  return result;
}

// Run all tests
async function runTests() {
  console.log('Starting Performance Tests');
  console.log(`Duration: ${DURATION}s`);
  console.log(`Connections: ${CONNECTIONS}\n`);

  try {
    const checkoutResult = await testCheckout();
    const paymentResult = await testPayment();

    // Performance validation
    console.log('\n=== Performance Summary ===');
    
    const checkoutP95 = checkoutResult.latency.p95;
    const paymentP95 = paymentResult.latency.p95;
    const checkoutErrorRate = (checkoutResult.errors / checkoutResult.requests.total) * 100;
    const paymentErrorRate = (paymentResult.errors / paymentResult.requests.total) * 100;

    console.log(`\nCheckout Service:`);
    console.log(`  P95 Latency: ${checkoutP95}ms ${checkoutP95 < 200 ? '✓' : '✗'} (target: <200ms)`);
    console.log(`  Error Rate: ${checkoutErrorRate.toFixed(2)}% ${checkoutErrorRate < 1 ? '✓' : '✗'} (target: <1%)`);
    
    console.log(`\nPayment Gateway:`);
    console.log(`  P95 Latency: ${paymentP95}ms ${paymentP95 < 200 ? '✓' : '✗'} (target: <200ms)`);
    console.log(`  Error Rate: ${paymentErrorRate.toFixed(2)}% ${paymentErrorRate < 1 ? '✓' : '✗'} (target: <1%)`);

    // Determine overall pass/fail
    const passed = checkoutP95 < 200 && paymentP95 < 200 && 
                   checkoutErrorRate < 1 && paymentErrorRate < 1;

    console.log(`\nOverall: ${passed ? 'PASSED ✓' : 'FAILED ✗'}`);
    process.exit(passed ? 0 : 1);
  } catch (error) {
    console.error('Performance test failed:', error);
    process.exit(1);
  }
}

// Execute tests
runTests();

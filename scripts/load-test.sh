#!/bin/bash

# Load Testing Script
# Usage: ./load-test.sh [environment]

ENVIRONMENT=${1:-staging}
DURATION=${2:-60}
USERS=${3:-1000}

echo "Starting load test for $ENVIRONMENT environment"
echo "Duration: ${DURATION}s"
echo "Concurrent users: $USERS"

if [ "$ENVIRONMENT" = "staging" ]; then
    CHECKOUT_URL="http://staging-checkout.example.com"
    PAYMENT_URL="http://staging-payment.example.com"
elif [ "$ENVIRONMENT" = "production" ]; then
    CHECKOUT_URL="https://checkout.example.com"
    PAYMENT_URL="https://payment.example.com"
else
    CHECKOUT_URL="http://localhost:8080"
    PAYMENT_URL="http://localhost:3000"
fi

# Test checkout endpoint
echo "Testing checkout service..."
ab -n 10000 -c $USERS -t $DURATION \
   -H "Content-Type: application/json" \
   -p test-data/checkout-payload.json \
   "${CHECKOUT_URL}/api/checkout/process"

# Test payment endpoint
echo "Testing payment gateway..."
ab -n 10000 -c $USERS -t $DURATION \
   -H "Content-Type: application/json" \
   -p test-data/payment-payload.json \
   "${PAYMENT_URL}/api/payments/process"

echo "Load testing completed!"

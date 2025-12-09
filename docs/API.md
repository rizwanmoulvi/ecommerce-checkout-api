# API Documentation

## Checkout Service API

### Base URL
```
http://localhost:8080/api
```

### Endpoints

#### Process Checkout
Creates a new order and initiates payment processing.

**Request:**
```http
POST /checkout/process
Content-Type: application/json

{
  "userId": "user-123",
  "items": [
    {
      "productId": "prod-456",
      "quantity": 2,
      "price": 29.99
    }
  ],
  "shippingAddress": {
    "street": "123 Main St",
    "city": "San Francisco",
    "state": "CA",
    "zipCode": "94102",
    "country": "US"
  },
  "paymentMethod": "stripe"
}
```

**Response:**
```json
{
  "orderId": "order-789",
  "totalAmount": 59.98,
  "tax": 5.24,
  "shipping": 9.99,
  "status": "PENDING",
  "paymentIntentId": "pi_abc123",
  "clientSecret": "pi_abc123_secret_xyz"
}
```

#### Create Subscription
Creates a new subscription for recurring billing.

**Request:**
```http
POST /subscriptions/create
Content-Type: application/json

{
  "userId": "user-123",
  "planId": "plan-premium",
  "amount": 29.99,
  "billingPeriod": "MONTHLY",
  "trialDays": 14,
  "paymentMethod": "stripe"
}
```

**Response:**
```json
{
  "subscriptionId": "sub-456",
  "userId": "user-123",
  "amount": 29.99,
  "billingPeriod": "MONTHLY",
  "status": "TRIALING",
  "currentPeriodStart": "2025-01-01T00:00:00Z",
  "currentPeriodEnd": "2025-01-15T00:00:00Z",
  "nextBillingDate": "2025-01-15T00:00:00Z"
}
```

#### Get Order Status
Retrieves the current status of an order.

**Request:**
```http
GET /checkout/orders/{orderId}
```

**Response:**
```json
{
  "orderId": "order-789",
  "userId": "user-123",
  "totalAmount": 75.21,
  "status": "COMPLETED",
  "items": [
    {
      "productId": "prod-456",
      "quantity": 2,
      "price": 29.99
    }
  ],
  "createdAt": "2025-01-01T12:00:00Z",
  "updatedAt": "2025-01-01T12:05:00Z"
}
```

---

## Payment Gateway API

### Base URL
```
http://localhost:3000/api
```

### Endpoints

#### Process Payment
Processes a payment through the specified provider.

**Request:**
```http
POST /payments/process
Content-Type: application/json

{
  "provider": "stripe",
  "amount": 100.00,
  "currency": "usd",
  "orderId": "order-789",
  "paymentMethod": "pm_card_visa"
}
```

**Response:**
```json
{
  "paymentIntentId": "pi_abc123",
  "clientSecret": "pi_abc123_secret_xyz",
  "status": "requires_confirmation",
  "amount": 100.00,
  "currency": "usd"
}
```

#### Confirm Payment
Confirms a payment intent.

**Request:**
```http
POST /payments/confirm
Content-Type: application/json

{
  "provider": "stripe",
  "paymentIntentId": "pi_abc123"
}
```

**Response:**
```json
{
  "paymentId": "pi_abc123",
  "status": "succeeded",
  "amount": 100.00,
  "currency": "usd"
}
```

#### Refund Payment
Processes a refund for a completed payment.

**Request:**
```http
POST /payments/refund
Content-Type: application/json

{
  "provider": "stripe",
  "paymentId": "ch_abc123",
  "amount": 50.00,
  "reason": "customer_request"
}
```

**Response:**
```json
{
  "refundId": "re_abc123",
  "status": "succeeded",
  "amount": 50.00,
  "currency": "usd"
}
```

#### Get Payment Status
Retrieves the current status of a payment.

**Request:**
```http
GET /payments/status/{paymentId}?provider=stripe
```

**Response:**
```json
{
  "paymentId": "pi_abc123",
  "status": "succeeded",
  "amount": 100.00,
  "currency": "usd",
  "created": "2025-01-01T12:00:00Z"
}
```

---

## Common Response Codes

| Code | Description |
|------|-------------|
| 200  | Success |
| 201  | Created |
| 400  | Bad Request - Invalid parameters |
| 401  | Unauthorized - Missing or invalid authentication |
| 404  | Not Found - Resource doesn't exist |
| 429  | Too Many Requests - Rate limit exceeded |
| 500  | Internal Server Error |
| 503  | Service Unavailable |

## Error Response Format

```json
{
  "error": {
    "code": "PAYMENT_FAILED",
    "message": "Payment processing failed",
    "details": {
      "reason": "insufficient_funds",
      "provider": "stripe"
    }
  }
}
```

## Rate Limiting

- Checkout API: 100 requests per minute per user
- Payment Gateway: 100 requests per minute per IP
- Webhooks: No rate limiting

## Authentication

Include API key in request headers:
```
Authorization: Bearer your-api-key-here
```

## Webhooks

### Stripe Webhook Events
- `payment_intent.succeeded`
- `payment_intent.failed`
- `charge.refunded`

### PayPal Webhook Events
- `PAYMENT.CAPTURE.COMPLETED`
- `PAYMENT.CAPTURE.DENIED`
- `PAYMENT.CAPTURE.REFUNDED`

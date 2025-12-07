# Architecture Overview

## System Architecture

The E-Commerce Checkout API follows a microservices architecture with event-driven communication patterns.

```
┌─────────────────────────────────────────────────────────────┐
│                         Client Layer                         │
│                    (Web/Mobile Apps)                         │
└──────────────────────┬──────────────────────────────────────┘
                       │
                       ▼
┌─────────────────────────────────────────────────────────────┐
│                      API Gateway                             │
│                   (Load Balancer)                            │
└──────────┬────────────────────┬─────────────────────────────┘
           │                    │
           ▼                    ▼
┌──────────────────┐   ┌──────────────────┐
│  Checkout        │   │  Payment         │
│  Service         │   │  Gateway         │
│  (Java/Spring)   │   │  (Node.js)       │
└────┬─────────────┘   └────┬─────────────┘
     │                      │
     │   ┌─────────────────┬┘
     │   │                 │
     ▼   ▼                 ▼
┌─────────────────────────────────────────┐
│         Apache Kafka                     │
│  (order-events, payment-events,         │
│   subscription-events)                   │
└──────────────┬──────────────────────────┘
               │
               ▼
┌──────────────────────────────────────────┐
│      Data Pipeline                        │
│      (Scala/Akka Streams)                 │
└──────────┬───────────────────────────────┘
           │
           ▼
┌──────────────────────────────────────────┐
│      Data Layer                           │
│  ┌──────────┐  ┌────────┐  ┌──────────┐ │
│  │PostgreSQL│  │ Redis  │  │Analytics │ │
│  └──────────┘  └────────┘  └──────────┘ │
└──────────────────────────────────────────┘
           │
           ▼
┌──────────────────────────────────────────┐
│      Monitoring Layer                     │
│  ┌──────────┐  ┌──────────┐             │
│  │Prometheus│  │ Grafana  │             │
│  └──────────┘  └──────────┘             │
└──────────────────────────────────────────┘
```

## Component Details

### 1. Checkout Service (Java/Spring Boot)
**Responsibilities:**
- Order management and processing
- Subscription lifecycle management
- Business logic validation
- Payment gateway integration
- Event publishing

**Technology Stack:**
- Java 17
- Spring Boot 3.2.0
- Spring Data JPA
- Spring Kafka
- Redis for caching
- PostgreSQL for persistence

**Key Features:**
- RESTful API with OpenAPI documentation
- Asynchronous subscription billing
- Distributed caching
- Metrics exposition (Prometheus)

### 2. Payment Gateway (Node.js/Express)
**Responsibilities:**
- Payment provider integration (Stripe, PayPal)
- Payment intent creation and confirmation
- Refund processing
- Webhook handling
- Payment state management

**Technology Stack:**
- Node.js 18
- Express.js
- Stripe SDK
- PayPal SDK
- Redis for caching
- KafkaJS

**Key Features:**
- Multi-provider support
- Payment intent caching (15-minute TTL)
- Rate limiting (100 req/min)
- Webhook signature verification
- Real-time metrics

### 3. Data Pipeline (Scala/Akka Streams)
**Responsibilities:**
- Real-time event processing
- Analytics aggregation
- Revenue metrics calculation
- Performance analytics
- Data persistence

**Technology Stack:**
- Scala 2.13
- Akka Streams 2.8.5
- Kafka Streams
- Circe for JSON
- Slick for database access

**Key Features:**
- Three parallel processing pipelines
- Batch processing (100 events/10s)
- Backpressure handling
- Error recovery
- Async database writes

## Data Flow

### Order Processing Flow
```
1. Client → Checkout Service: POST /api/checkout/process
2. Checkout Service → Payment Gateway: Create payment intent
3. Payment Gateway → Stripe/PayPal: Initialize payment
4. Stripe/PayPal → Payment Gateway: Return client secret
5. Payment Gateway → Checkout Service: Payment intent details
6. Checkout Service → Database: Save order (PENDING)
7. Checkout Service → Kafka: Publish order-events
8. Checkout Service → Client: Return order details
9. Client → Payment Gateway: Confirm payment
10. Payment Gateway → Stripe/PayPal: Confirm payment
11. Stripe/PayPal → Payment Gateway: Payment status
12. Payment Gateway → Kafka: Publish payment-events
13. Checkout Service (Kafka Consumer) → Database: Update order (COMPLETED)
14. Data Pipeline → Analytics: Process metrics
```

### Subscription Billing Flow
```
1. Checkout Service (Scheduled Job): Check due subscriptions
2. Checkout Service → Payment Gateway: Process subscription payment
3. Payment Gateway → Stripe/PayPal: Create payment
4. Stripe/PayPal → Payment Gateway: Payment result
5. Payment Gateway → Kafka: Publish subscription-events
6. Checkout Service → Database: Update subscription status
7. Data Pipeline → Analytics: Calculate MRR
```

## Event Schema

### Order Event
```json
{
  "orderId": "string",
  "userId": "string",
  "amount": "number",
  "status": "PENDING|COMPLETED|FAILED",
  "timestamp": "long"
}
```

### Payment Event
```json
{
  "paymentId": "string",
  "orderId": "string",
  "amount": "number",
  "provider": "stripe|paypal",
  "status": "SUCCESS|FAILED|REFUNDED",
  "timestamp": "long"
}
```

### Subscription Event
```json
{
  "subscriptionId": "string",
  "userId": "string",
  "amount": "number",
  "billingPeriod": "MONTHLY|YEARLY",
  "status": "ACTIVE|CANCELLED|PAUSED",
  "timestamp": "long"
}
```

## Scaling Strategy

### Horizontal Scaling
- All services are stateless
- Kubernetes HPA configured for auto-scaling
- Min 3 replicas, max 10 per service
- CPU threshold: 70%
- Memory threshold: 80%

### Database Scaling
- PostgreSQL read replicas for analytics
- Connection pooling (HikariCP, max 20 connections)
- Index optimization on frequently queried columns

### Cache Strategy
- Redis for hot data (payment intents, session data)
- TTL-based eviction (15 minutes default)
- Cache-aside pattern

### Message Queue
- Kafka partitioning for parallel processing
- Consumer groups for load distribution
- 3 topic replicas for fault tolerance

## Security

### Authentication & Authorization
- JWT-based authentication
- API key validation
- Role-based access control

### Data Protection
- TLS 1.3 for all external communication
- Secrets stored in Kubernetes secrets
- Payment data tokenization
- PCI DSS compliance

### Rate Limiting
- Per-user limits (100 req/min)
- Per-IP limits (1000 req/min)
- Exponential backoff for retries

## Monitoring & Observability

### Metrics
- Request rate, latency, error rate (RED metrics)
- Business metrics (orders, revenue, conversions)
- Infrastructure metrics (CPU, memory, disk)

### Logging
- Structured JSON logging
- Centralized log aggregation
- Log levels: INFO, WARN, ERROR

### Alerting
- High error rate (>5%)
- Slow response time (P95 >200ms)
- Low success rate (<95%)
- Service downtime

### Dashboards
- System overview (uptime, throughput)
- Payment analytics (success rate, provider distribution)
- Business metrics (revenue, MRR, subscriptions)

## Disaster Recovery

### Backup Strategy
- PostgreSQL daily backups (retained 30 days)
- Point-in-time recovery enabled
- Cross-region replication

### High Availability
- Multi-AZ deployment
- 3 replicas per service minimum
- Circuit breaker pattern
- Graceful degradation

### Recovery Time Objectives
- RTO: 1 hour
- RPO: 15 minutes

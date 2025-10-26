package com.ecommerce.pipeline

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto._

import java.time.LocalDateTime

// Domain models for events
case class OrderEvent(
  id: String,
  userId: String,
  status: String,
  totalAmount: BigDecimal,
  currency: String,
  createdAt: LocalDateTime
)

object OrderEvent {
  implicit val decoder: Decoder[OrderEvent] = deriveDecoder[OrderEvent]
  implicit val encoder: Encoder[OrderEvent] = deriveEncoder[OrderEvent]
}

case class PaymentEvent(
  eventType: String,
  orderId: Option[String],
  paymentIntentId: String,
  amount: Option[BigDecimal],
  currency: Option[String],
  timestamp: String
)

object PaymentEvent {
  implicit val decoder: Decoder[PaymentEvent] = deriveDecoder[PaymentEvent]
  implicit val encoder: Encoder[PaymentEvent] = deriveEncoder[PaymentEvent]
}

case class SubscriptionEvent(
  id: String,
  userId: String,
  planId: String,
  status: String,
  amount: BigDecimal,
  billingPeriod: String,
  createdAt: LocalDateTime
)

object SubscriptionEvent {
  implicit val decoder: Decoder[SubscriptionEvent] = deriveDecoder[SubscriptionEvent]
  implicit val encoder: Encoder[SubscriptionEvent] = deriveEncoder[SubscriptionEvent]
}

// Analytics models
case class OrderAnalytics(
  orderId: String,
  userId: String,
  orderValue: BigDecimal,
  orderStatus: String,
  processingTimeMs: Long,
  timestamp: LocalDateTime
)

case class PaymentAnalytics(
  paymentIntentId: String,
  eventType: String,
  amount: BigDecimal,
  success: Boolean,
  timestamp: LocalDateTime
)

case class SubscriptionAnalytics(
  subscriptionId: String,
  userId: String,
  planId: String,
  mrr: BigDecimal,  // Monthly Recurring Revenue
  status: String,
  timestamp: LocalDateTime
)

case class RevenueMetrics(
  totalRevenue: BigDecimal,
  orderCount: Long,
  avgOrderValue: BigDecimal,
  period: String,
  timestamp: LocalDateTime
)

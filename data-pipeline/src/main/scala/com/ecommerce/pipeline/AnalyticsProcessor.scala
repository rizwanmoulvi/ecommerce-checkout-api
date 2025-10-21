package com.ecommerce.pipeline

import akka.NotUsed
import akka.stream.scaladsl.Flow
import com.typesafe.scalalogging.LazyLogging

import java.time.LocalDateTime
import scala.concurrent.duration._

class AnalyticsProcessor extends LazyLogging {

  def processOrderAnalytics(): Flow[OrderEvent, OrderAnalytics, NotUsed] = {
    Flow[OrderEvent]
      .map { event =>
        logger.info(s"Processing order analytics for order ${event.id}")
        
        // Calculate processing metrics
        val processingTime = System.currentTimeMillis() // Simplified
        
        OrderAnalytics(
          orderId = event.id,
          userId = event.userId,
          orderValue = event.totalAmount,
          orderStatus = event.status,
          processingTimeMs = processingTime,
          timestamp = LocalDateTime.now()
        )
      }
      .groupedWithin(100, 10.seconds)
      .mapConcat { batch =>
        logger.info(s"Processed batch of ${batch.size} order analytics")
        
        // Aggregate metrics
        val totalRevenue = batch.map(_.orderValue).sum
        val avgOrderValue = if (batch.nonEmpty) totalRevenue / batch.size else BigDecimal(0)
        
        logger.info(f"Batch metrics - Total revenue: $$${totalRevenue}%.2f, Avg order: $$${avgOrderValue}%.2f")
        
        batch
      }
  }

  def processPaymentAnalytics(): Flow[PaymentEvent, PaymentAnalytics, NotUsed] = {
    Flow[PaymentEvent]
      .map { event =>
        logger.info(s"Processing payment analytics for ${event.paymentIntentId}")
        
        val amount = event.amount.getOrElse(BigDecimal(0))
        val success = event.eventType match {
          case "PAYMENT_CONFIRMED" | "PAYMENT_INTENT_CREATED" => true
          case _ => false
        }
        
        PaymentAnalytics(
          paymentIntentId = event.paymentIntentId,
          eventType = event.eventType,
          amount = amount,
          success = success,
          timestamp = LocalDateTime.now()
        )
      }
      .groupedWithin(100, 10.seconds)
      .mapConcat { batch =>
        val successCount = batch.count(_.success)
        val failureCount = batch.size - successCount
        val successRate = if (batch.nonEmpty) (successCount.toDouble / batch.size) * 100 else 0.0
        
        logger.info(f"Payment batch - Success: $successCount, Failed: $failureCount, Rate: $successRate%.2f%%")
        
        batch
      }
  }

  def processSubscriptionAnalytics(): Flow[SubscriptionEvent, SubscriptionAnalytics, NotUsed] = {
    Flow[SubscriptionEvent]
      .map { event =>
        logger.info(s"Processing subscription analytics for ${event.id}")
        
        // Calculate MRR based on billing period
        val mrr = event.billingPeriod match {
          case "MONTHLY" => event.amount
          case "YEARLY" => event.amount / 12
          case "QUARTERLY" => event.amount / 3
          case _ => BigDecimal(0)
        }
        
        SubscriptionAnalytics(
          subscriptionId = event.id,
          userId = event.userId,
          planId = event.planId,
          mrr = mrr,
          status = event.status,
          timestamp = LocalDateTime.now()
        )
      }
      .groupedWithin(50, 15.seconds)
      .mapConcat { batch =>
        val totalMRR = batch.filter(_.status == "ACTIVE").map(_.mrr).sum
        val activeCount = batch.count(_.status == "ACTIVE")
        
        logger.info(f"Subscription batch - Active: $activeCount, Total MRR: $$${totalMRR}%.2f")
        
        batch
      }
  }
}

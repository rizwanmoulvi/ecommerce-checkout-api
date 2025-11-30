package com.ecommerce.pipeline

import akka.actor.ActorSystem
import akka.stream.scaladsl.{Sink, Source}
import akka.testkit.TestKit
import com.ecommerce.pipeline.models._
import org.scalatest.BeforeAndAfterAll
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpecLike
import scala.concurrent.duration._
import scala.concurrent.Await

class AnalyticsProcessorSpec
    extends TestKit(ActorSystem("AnalyticsProcessorSpec"))
    with AnyWordSpecLike
    with Matchers
    with BeforeAndAfterAll {

  override def afterAll(): Unit = {
    TestKit.shutdownActorSystem(system)
  }

  "AnalyticsProcessor" should {
    "process order analytics correctly" in {
      val orderEvents = List(
        OrderEvent("order1", "user1", 100.00, "COMPLETED", System.currentTimeMillis()),
        OrderEvent("order2", "user2", 200.00, "COMPLETED", System.currentTimeMillis()),
        OrderEvent("order3", "user3", 150.00, "FAILED", System.currentTimeMillis())
      )

      val result = Source(orderEvents)
        .via(AnalyticsProcessor.processOrderAnalytics())
        .runWith(Sink.head)

      val analytics = Await.result(result, 5.seconds)
      analytics.totalRevenue shouldBe 300.00
      analytics.orderCount shouldBe 3
      analytics.averageOrderValue shouldBe 100.00
    }

    "calculate payment success rate correctly" in {
      val paymentEvents = List(
        PaymentEvent("payment1", "order1", 100.00, "stripe", "SUCCESS", System.currentTimeMillis()),
        PaymentEvent("payment2", "order2", 200.00, "paypal", "SUCCESS", System.currentTimeMillis()),
        PaymentEvent("payment3", "order3", 150.00, "stripe", "FAILED", System.currentTimeMillis()),
        PaymentEvent("payment4", "order4", 300.00, "stripe", "SUCCESS", System.currentTimeMillis())
      )

      val result = Source(paymentEvents)
        .via(AnalyticsProcessor.processPaymentAnalytics())
        .runWith(Sink.head)

      val analytics = Await.result(result, 5.seconds)
      analytics.successRate shouldBe 75.0
      analytics.totalAmount shouldBe 600.00
    }

    "calculate MRR for subscriptions" in {
      val subscriptionEvents = List(
        SubscriptionEvent("sub1", "user1", 10.00, "MONTHLY", "ACTIVE", System.currentTimeMillis()),
        SubscriptionEvent("sub2", "user2", 100.00, "YEARLY", "ACTIVE", System.currentTimeMillis()),
        SubscriptionEvent("sub3", "user3", 20.00, "MONTHLY", "CANCELLED", System.currentTimeMillis())
      )

      val result = Source(subscriptionEvents)
        .via(AnalyticsProcessor.processSubscriptionAnalytics())
        .runWith(Sink.head)

      val analytics = Await.result(result, 5.seconds)
      // MRR = (10 + 20) + (100/12) ≈ 38.33
      analytics.mrr should be > 38.0
      analytics.mrr should be < 39.0
      analytics.activeSubscriptions shouldBe 1
      analytics.churnedSubscriptions shouldBe 1
    }

    "batch events correctly" in {
      val events = (1 to 150).map(i => 
        OrderEvent(s"order$i", s"user$i", 100.00, "COMPLETED", System.currentTimeMillis())
      )

      val result = Source(events)
        .via(AnalyticsProcessor.processOrderAnalytics())
        .runWith(Sink.seq)

      val batches = Await.result(result, 10.seconds)
      batches.length shouldBe 2 // 100 + 50
    }

    "handle empty event streams" in {
      val result = Source.empty[OrderEvent]
        .via(AnalyticsProcessor.processOrderAnalytics())
        .runWith(Sink.seq)

      val analytics = Await.result(result, 5.seconds)
      analytics shouldBe empty
    }

    "calculate revenue metrics by period" in {
      val now = System.currentTimeMillis()
      val orderEvents = List(
        OrderEvent("order1", "user1", 100.00, "COMPLETED", now - 2.days.toMillis),
        OrderEvent("order2", "user2", 200.00, "COMPLETED", now - 1.day.toMillis),
        OrderEvent("order3", "user3", 150.00, "COMPLETED", now)
      )

      val result = Source(orderEvents)
        .via(AnalyticsProcessor.processOrderAnalytics())
        .runWith(Sink.head)

      val analytics = Await.result(result, 5.seconds)
      analytics.totalRevenue shouldBe 450.00
    }
  }
}

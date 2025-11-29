package com.ecommerce.pipeline

import akka.actor.ActorSystem
import akka.kafka.ConsumerSettings
import akka.stream.scaladsl.Sink
import akka.testkit.TestKit
import org.apache.kafka.common.serialization.StringDeserializer
import org.scalatest.BeforeAndAfterAll
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpecLike
import scala.concurrent.Await
import scala.concurrent.duration._

class KafkaConsumerServiceSpec
    extends TestKit(ActorSystem("KafkaConsumerServiceSpec"))
    with AnyWordSpecLike
    with Matchers
    with BeforeAndAfterAll {

  implicit val ec = system.dispatcher

  override def afterAll(): Unit = {
    TestKit.shutdownActorSystem(system)
  }

  "KafkaConsumerService" should {
    "parse order events correctly" in {
      val jsonMessage = """
        {
          "orderId": "order-123",
          "userId": "user-456",
          "amount": 150.00,
          "status": "COMPLETED",
          "timestamp": 1234567890
        }
      """

      val result = io.circe.parser.decode[com.ecommerce.pipeline.models.OrderEvent](jsonMessage)
      
      result.isRight shouldBe true
      result.map { event =>
        event.orderId shouldBe "order-123"
        event.userId shouldBe "user-456"
        event.amount shouldBe 150.00
        event.status shouldBe "COMPLETED"
      }
    }

    "parse payment events correctly" in {
      val jsonMessage = """
        {
          "paymentId": "payment-123",
          "orderId": "order-456",
          "amount": 200.00,
          "provider": "stripe",
          "status": "SUCCESS",
          "timestamp": 1234567890
        }
      """

      val result = io.circe.parser.decode[com.ecommerce.pipeline.models.PaymentEvent](jsonMessage)
      
      result.isRight shouldBe true
      result.map { event =>
        event.paymentId shouldBe "payment-123"
        event.provider shouldBe "stripe"
        event.status shouldBe "SUCCESS"
      }
    }

    "parse subscription events correctly" in {
      val jsonMessage = """
        {
          "subscriptionId": "sub-123",
          "userId": "user-789",
          "amount": 29.99,
          "billingPeriod": "MONTHLY",
          "status": "ACTIVE",
          "timestamp": 1234567890
        }
      """

      val result = io.circe.parser.decode[com.ecommerce.pipeline.models.SubscriptionEvent](jsonMessage)
      
      result.isRight shouldBe true
      result.map { event =>
        event.subscriptionId shouldBe "sub-123"
        event.billingPeriod shouldBe "MONTHLY"
        event.status shouldBe "ACTIVE"
      }
    }

    "handle malformed JSON gracefully" in {
      val invalidJson = """{"invalid": "data"""

      val result = io.circe.parser.decode[com.ecommerce.pipeline.models.OrderEvent](invalidJson)
      
      result.isLeft shouldBe true
    }

    "create consumer settings with correct configuration" in {
      val consumerSettings = ConsumerSettings(system, new StringDeserializer, new StringDeserializer)
        .withBootstrapServers("localhost:9092")
        .withGroupId("test-group")

      consumerSettings.properties("bootstrap.servers") shouldBe "localhost:9092"
      consumerSettings.properties("group.id") shouldBe "test-group"
    }
  }
}

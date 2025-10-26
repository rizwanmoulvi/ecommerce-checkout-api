package com.ecommerce.pipeline

import akka.actor.typed.ActorSystem
import akka.kafka.scaladsl.Consumer
import akka.kafka.{ConsumerSettings, Subscriptions}
import akka.stream.scaladsl.Source
import com.typesafe.config.ConfigFactory
import com.typesafe.scalalogging.LazyLogging
import io.circe.parser._
import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.common.serialization.StringDeserializer

class KafkaConsumerService(implicit system: ActorSystem[Nothing]) extends LazyLogging {

  private val config = ConfigFactory.load()

  private val consumerSettings: ConsumerSettings[String, String] =
    ConsumerSettings(system, new StringDeserializer, new StringDeserializer)
      .withBootstrapServers(config.getString("kafka.bootstrap-servers"))
      .withGroupId(config.getString("kafka.consumer.group-id"))
      .withProperty(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest")
      .withProperty(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "true")

  def orderEventsSource(): Source[OrderEvent, Consumer.Control] = {
    logger.info("Creating order events source")
    
    Consumer
      .plainSource(consumerSettings, Subscriptions.topics("order-events"))
      .map { record =>
        logger.debug(s"Received order event: ${record.value()}")
        parse(record.value()).flatMap(_.as[OrderEvent]) match {
          case Right(event) => event
          case Left(error) =>
            logger.error(s"Failed to parse order event: $error")
            throw new RuntimeException(s"Parse error: $error")
        }
      }
  }

  def paymentEventsSource(): Source[PaymentEvent, Consumer.Control] = {
    logger.info("Creating payment events source")
    
    Consumer
      .plainSource(consumerSettings, Subscriptions.topics("payment-events"))
      .map { record =>
        logger.debug(s"Received payment event: ${record.value()}")
        parse(record.value()).flatMap(_.as[PaymentEvent]) match {
          case Right(event) => event
          case Left(error) =>
            logger.error(s"Failed to parse payment event: $error")
            throw new RuntimeException(s"Parse error: $error")
        }
      }
  }

  def subscriptionEventsSource(): Source[SubscriptionEvent, Consumer.Control] = {
    logger.info("Creating subscription events source")
    
    Consumer
      .plainSource(consumerSettings, Subscriptions.topics("subscription-events"))
      .map { record =>
        logger.debug(s"Received subscription event: ${record.value()}")
        parse(record.value()).flatMap(_.as[SubscriptionEvent]) match {
          case Right(event) => event
          case Left(error) =>
            logger.error(s"Failed to parse subscription event: $error")
            throw new RuntimeException(s"Parse error: $error")
        }
      }
  }
}

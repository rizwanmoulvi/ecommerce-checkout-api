package com.ecommerce.pipeline

import akka.actor.typed.ActorSystem
import akka.actor.typed.scaladsl.Behaviors
import akka.stream.scaladsl.{Sink, Source}
import com.typesafe.config.ConfigFactory
import com.typesafe.scalalogging.LazyLogging

import scala.concurrent.ExecutionContext
import scala.util.{Failure, Success}

object DataPipelineApp extends App with LazyLogging {

  implicit val system: ActorSystem[Nothing] = ActorSystem(Behaviors.empty, "DataPipeline")
  implicit val ec: ExecutionContext = system.executionContext

  val config = ConfigFactory.load()

  logger.info("Starting Data Processing Pipeline...")
  logger.info(s"Kafka brokers: ${config.getString("kafka.bootstrap-servers")}")

  // Initialize services
  val kafkaConsumer = new KafkaConsumerService()
  val analyticsProcessor = new AnalyticsProcessor()
  val databaseWriter = new DatabaseWriter()

  // Start order processing pipeline
  val orderPipeline = kafkaConsumer.orderEventsSource()
    .via(analyticsProcessor.processOrderAnalytics())
    .via(databaseWriter.writeAnalytics())
    .runWith(Sink.ignore)

  orderPipeline.onComplete {
    case Success(_) => 
      logger.info("Order processing pipeline completed successfully")
    case Failure(ex) => 
      logger.error("Order processing pipeline failed", ex)
      system.terminate()
  }

  // Start payment processing pipeline
  val paymentPipeline = kafkaConsumer.paymentEventsSource()
    .via(analyticsProcessor.processPaymentAnalytics())
    .via(databaseWriter.writeAnalytics())
    .runWith(Sink.ignore)

  paymentPipeline.onComplete {
    case Success(_) => 
      logger.info("Payment processing pipeline completed successfully")
    case Failure(ex) => 
      logger.error("Payment processing pipeline failed", ex)
      system.terminate()
  }

  // Start subscription processing pipeline
  val subscriptionPipeline = kafkaConsumer.subscriptionEventsSource()
    .via(analyticsProcessor.processSubscriptionAnalytics())
    .via(databaseWriter.writeAnalytics())
    .runWith(Sink.ignore)

  subscriptionPipeline.onComplete {
    case Success(_) => 
      logger.info("Subscription processing pipeline completed successfully")
    case Failure(ex) => 
      logger.error("Subscription processing pipeline failed", ex)
      system.terminate()
  }

  logger.info("All pipelines started successfully")

  // Graceful shutdown
  sys.addShutdownHook {
    logger.info("Shutting down Data Processing Pipeline...")
    system.terminate()
  }
}

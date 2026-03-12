package com.fd.payment.impl.ports

import com.fd.payment.impl.domain.JsonCodecs._
import com.fd.payment.interfaces.domain.PaymentEvent
import com.fd.payment.interfaces.ports.{EventPublisher, Metrics}
import io.circe.syntax._
import org.apache.kafka.clients.producer.{KafkaProducer, Producer, ProducerRecord}
import org.slf4j.LoggerFactory

import java.nio.charset.StandardCharsets
import java.util.Properties

/** Kafka-based publisher implementation using kafka-clients. */
final class KafkaEventPublisher(producer: KafkaProducerClient, topic: String, metrics: Metrics) extends EventPublisher {
  private val logger = LoggerFactory.getLogger(getClass)

  def this(bootstrapServers: String, topic: String, metrics: Metrics) =
    this(new KafkaProducerClientImpl(bootstrapServers), topic, metrics)

  /**
    * Publish an event to Kafka and wait for broker acknowledgement.
    *
    * @param key partition key for ordering
    * @param event payload to publish
    * @param headers message headers for traceability
    * @return Right(()) on success or Left(error) on failure
    */
  override def publish(key: String, event: PaymentEvent, headers: Map[String, String]): Either[Throwable, Unit] = {
    val start = System.nanoTime()
    try {
      val record = new ProducerRecord[String, String](topic, key, event.asJson.noSpaces)
      headers.foreach { case (k, v) =>
        record.headers().add(k, v.getBytes(StandardCharsets.UTF_8))
      }
      producer.send(record)
      val durationMs = (System.nanoTime() - start) / 1000000
      metrics.recordPublish("success", durationMs)
      logger.info("kafka.publish.success topic={} key={} durationMs={}", topic, key, durationMs)
      Right(())
    } catch {
      case e: Throwable =>
        val durationMs = (System.nanoTime() - start) / 1000000
        metrics.recordPublish("failure", durationMs)
        logger.error("kafka.publish.failure topic={} key={} durationMs={} error={}", topic, key, durationMs, e.getMessage)
        Left(e)
    }
  }
}

/** Minimal producer client abstraction to enable unit testing without Kafka. */
trait KafkaProducerClient {
  /** Send a record to Kafka and block until acknowledgement. */
  def send(record: ProducerRecord[String, String]): Unit
}

/** Default Kafka producer client wrapping kafka-clients. */
final class KafkaProducerClientImpl(producer: Producer[String, String]) extends KafkaProducerClient {
  def this(bootstrapServers: String) = this(KafkaProducerClientImpl.buildProducer(bootstrapServers))

  override def send(record: ProducerRecord[String, String]): Unit = {
    producer.send(record).get()
  }
}

object KafkaProducerClientImpl {
  private def buildProducer(bootstrapServers: String): Producer[String, String] = {
    val props = new Properties()
    props.put("bootstrap.servers", bootstrapServers)
    props.put("key.serializer", "org.apache.kafka.common.serialization.StringSerializer")
    props.put("value.serializer", "org.apache.kafka.common.serialization.StringSerializer")
    props.put("acks", "all")
    new KafkaProducer[String, String](props)
  }
}

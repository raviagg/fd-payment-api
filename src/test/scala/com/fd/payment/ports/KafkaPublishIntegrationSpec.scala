// Integration test file using Testcontainers.
package com.fd.payment.integration

import com.dimafeng.testcontainers.KafkaContainer
import com.fd.payment.impl.ports.{KafkaEventPublisher, PrometheusMetrics}
import com.fd.payment.interfaces.domain._
import io.prometheus.client.CollectorRegistry
import org.apache.kafka.clients.consumer.KafkaConsumer
import org.apache.kafka.common.serialization.StringDeserializer
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers
import org.scalatest.Assertions.assume
import org.testcontainers.DockerClientFactory

import java.time.Duration
import java.util.Properties
import scala.jdk.CollectionConverters._

/** Integration test that publishes to a real Kafka broker via Testcontainers. */
final class KafkaPublishIntegrationSpec extends AnyWordSpec with Matchers {
  private def withContainer[A](f: KafkaContainer => A): A = {
    val container = KafkaContainer()
    container.start()
    try f(container)
    finally container.stop()
  }

  "KafkaEventPublisher" should {
    "publish event to Kafka topic with headers" in {
      // Skip the integration test if Docker is not available on this host.
      assume(DockerClientFactory.instance().isDockerAvailable, "Docker is not available for Testcontainers")

      withContainer { container =>
        // Arrange: Kafka publisher wired to Testcontainers broker.
        val topic = "fraud.payment.events.v1"
        val metrics = new PrometheusMetrics(new CollectorRegistry)
        val publisher = new KafkaEventPublisher(container.bootstrapServers, topic, metrics)

        val event = PaymentEvent(
          eventId = "evt_it_1",
          eventType = "PAYMENT_AUTHORIZED",
          occurredAt = "2026-03-10T10:15:00Z",
          merchant = Merchant("m_1", "Acme", "5732", "US"),
          payment = Payment(
            paymentId = "p_1",
            orderId = "o_1",
            amount = Amount(1299, "USD"),
            method = Method("CARD", "411111", "4242")
          ),
          customer = Customer("c_1", "hash", "198.51.100.10", "dev_1"),
          metadata = EventMetadata("WEB", "checkout")
        )

        val headers = Map(
          "event_id" -> event.eventId,
          "event_type" -> event.eventType,
          "trace_id" -> "trc_it_1",
          "schema_version" -> "1",
          "produced_at" -> "2026-03-10T10:15:30Z"
        )

        // Act: publish the event.
        publisher.publish("m_1", event, headers) shouldBe Right(())

        // Assert: consume and verify key, payload, and headers.
        val props = new Properties()
        props.put("bootstrap.servers", container.bootstrapServers)
        props.put("group.id", "fd-payment-api-it")
        props.put("auto.offset.reset", "earliest")
        props.put("key.deserializer", classOf[StringDeserializer].getName)
        props.put("value.deserializer", classOf[StringDeserializer].getName)

        val consumer = new KafkaConsumer[String, String](props)
        consumer.subscribe(java.util.Collections.singletonList(topic))

        val records = consumer.poll(Duration.ofSeconds(5)).asScala.toList
        records should not be empty

        val record = records.head
        record.key() shouldBe "m_1"
        record.value() should include("evt_it_1")
        record.headers().lastHeader("event_id").value() should not be null
        record.headers().lastHeader("trace_id").value() should not be null

        consumer.close()
      }
    }

    "allow multiple events to be published in sequence" in {
      // Skip the integration test if Docker is not available on this host.
      assume(DockerClientFactory.instance().isDockerAvailable, "Docker is not available for Testcontainers")

      withContainer { container =>
        // Arrange: Kafka publisher and two distinct events.
        val topic = "fraud.payment.events.v1"
        val metrics = new PrometheusMetrics(new CollectorRegistry)
        val publisher = new KafkaEventPublisher(container.bootstrapServers, topic, metrics)

        val eventA = PaymentEvent(
          eventId = "evt_it_a",
          eventType = "PAYMENT_AUTHORIZED",
          occurredAt = "2026-03-10T10:15:00Z",
          merchant = Merchant("m_1", "Acme", "5732", "US"),
          payment = Payment(
            paymentId = "p_a",
            orderId = "o_a",
            amount = Amount(100, "USD"),
            method = Method("CARD", "411111", "1111")
          ),
          customer = Customer("c_1", "hash", "198.51.100.10", "dev_1"),
          metadata = EventMetadata("WEB", "checkout")
        )

        val eventB = eventA.copy(eventId = "evt_it_b", payment = eventA.payment.copy(paymentId = "p_b"))

        val headersA = Map("event_id" -> eventA.eventId, "trace_id" -> "trc_a")
        val headersB = Map("event_id" -> eventB.eventId, "trace_id" -> "trc_b")

        // Act: publish both events.
        publisher.publish("m_1", eventA, headersA) shouldBe Right(())
        publisher.publish("m_1", eventB, headersB) shouldBe Right(())

        // Assert: at least two records are available.
        val props = new Properties()
        props.put("bootstrap.servers", container.bootstrapServers)
        props.put("group.id", "fd-payment-api-it-2")
        props.put("auto.offset.reset", "earliest")
        props.put("key.deserializer", classOf[StringDeserializer].getName)
        props.put("value.deserializer", classOf[StringDeserializer].getName)

        val consumer = new KafkaConsumer[String, String](props)
        consumer.subscribe(java.util.Collections.singletonList(topic))
        val records = consumer.poll(Duration.ofSeconds(5)).asScala.toList
        records.size should be >= 2
        consumer.close()
      }
    }
  }
}

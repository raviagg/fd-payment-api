// Unit test file.
package com.fd.payment.impl.ports

import com.fd.payment.interfaces.domain._
import io.prometheus.client.CollectorRegistry
import org.apache.kafka.clients.producer.ProducerRecord
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

/** Unit tests for KafkaEventPublisher without real Kafka. */
final class KafkaEventPublisherSpec extends AnyWordSpec with Matchers {
  private final class RecordingClient extends KafkaProducerClient {
    var lastRecord: Option[ProducerRecord[String, String]] = None
    override def send(record: ProducerRecord[String, String]): Unit = {
      lastRecord = Some(record)
    }
  }

  private final class FailingClient extends KafkaProducerClient {
    override def send(record: ProducerRecord[String, String]): Unit =
      throw new RuntimeException("send failed")
  }

  private def metrics = new PrometheusMetrics(new CollectorRegistry)

  "KafkaEventPublisher.publish" should {
    "serialize event and attach headers" in {
      // Verify publish serializes the event and adds headers.
      val client = new RecordingClient
      val publisher = new KafkaEventPublisher(client, "topic-x", metrics)

      val event = PaymentEvent(
        eventId = "evt_1",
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

      val headers = Map("trace_id" -> "trc_1", "event_id" -> "evt_1")

      publisher.publish("m_1", event, headers) shouldBe Right(())
      val record = client.lastRecord.get
      record.topic() shouldBe "topic-x"
      record.key() shouldBe "m_1"
      record.value() should include("evt_1")
      record.headers().lastHeader("trace_id").value() should not be null
      record.headers().lastHeader("event_id").value() should not be null
    }

    "return Left when publisher throws" in {
      // Verify publish failures are captured as Left.
      val publisher = new KafkaEventPublisher(new FailingClient, "topic-x", metrics)
      val event = PaymentEvent(
        eventId = "evt_1",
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

      publisher.publish("m_1", event, Map.empty).isLeft shouldBe true
    }
  }
}

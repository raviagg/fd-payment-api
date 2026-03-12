// Unit test file.
package com.fd.payment.ports

import com.fd.payment.interfaces.domain._
import com.fd.payment.interfaces.ports.EventPublisher
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

/** Contract tests for publisher behavior. */
final class EventPublisherSpec extends AnyWordSpec with Matchers {
  private def sampleEvent: PaymentEvent =
    PaymentEvent(
      eventId = "evt_123",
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

  private final class RecordingPublisher extends EventPublisher {
    var calls: Int = 0
    var lastKey: Option[String] = None
    var lastHeaders: Map[String, String] = Map.empty
    override def publish(key: String, event: PaymentEvent, headers: Map[String, String]): Either[Throwable, Unit] = {
      calls += 1
      lastKey = Some(key)
      lastHeaders = headers
      Right(())
    }
  }

  "EventPublisher" should {
    "publish event with partition key" in {
      // Verify publish is invoked with the provided partition key.
      val publisher = new RecordingPublisher
      publisher.publish("m_1", sampleEvent, Map.empty)
      publisher.calls shouldBe 1
      publisher.lastKey shouldBe Some("m_1")
    }

    "publish event with headers" in {
      // Verify publish receives headers passed by the caller.
      val publisher = new RecordingPublisher
      val headers = Map("trace_id" -> "trc_1", "event_id" -> "evt_123")
      publisher.publish("m_1", sampleEvent, headers)
      publisher.lastHeaders shouldBe headers
    }

    "propagate publish failures" in {
      // Verify publish failures are surfaced as Left.
      val publisher = new EventPublisher {
        override def publish(key: String, event: PaymentEvent, headers: Map[String, String]): Either[Throwable, Unit] =
          Left(new RuntimeException("publish failed"))
      }

      publisher.publish("m_1", sampleEvent, Map.empty).isLeft shouldBe true
    }
  }
}

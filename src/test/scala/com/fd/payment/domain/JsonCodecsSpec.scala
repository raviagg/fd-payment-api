// Unit test file.
package com.fd.payment.impl.domain

import com.fd.payment.interfaces.domain._
import io.circe.parser.decode
import io.circe.syntax._
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

/** Unit tests for JSON codec round-tripping. */
final class JsonCodecsSpec extends AnyWordSpec with Matchers {
  import JsonCodecs._

  "JsonCodecs" should {
    "round-trip PaymentEvent JSON" in {
      // Verify PaymentEvent encodes and decodes without loss.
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

      val json = event.asJson.noSpaces
      decode[PaymentEvent](json) shouldBe Right(event)
    }

    "round-trip ErrorResponse JSON" in {
      // Verify ErrorResponse encodes and decodes without loss.
      val err = ErrorResponse(
        status = "REJECTED",
        error = ErrorDetail(
          code = "VALIDATION_ERROR",
          message = "invalid",
          details = List(ErrorField("field", "issue"))
        ),
        traceId = "trc_1"
      )

      val json = err.asJson.noSpaces
      decode[ErrorResponse](json) shouldBe Right(err)
    }

    "round-trip AcceptResponse JSON" in {
      // Verify AcceptResponse encodes and decodes without loss.
      val accept = AcceptResponse(
        status = "ACCEPTED",
        eventId = "evt_1",
        topic = "fraud.payment.events.v1",
        partitionKey = "m_1",
        receivedAt = "2026-03-10T10:15:30Z",
        traceId = "trc_1"
      )

      val json = accept.asJson.noSpaces
      decode[AcceptResponse](json) shouldBe Right(accept)
    }
  }
}

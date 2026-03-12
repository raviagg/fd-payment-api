// Unit test file.
package com.fd.payment.ports

import com.fd.payment.interfaces.domain._
import com.fd.payment.interfaces.ports.Validator
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

/** Contract tests that encode expected validation rules. */
final class ValidatorSpec extends AnyWordSpec with Matchers {
  private def validEvent: PaymentEvent =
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

  private final class BasicValidator extends Validator[PaymentEvent] {
    override def validate(v: PaymentEvent): Either[Throwable, Unit] = {
      if (v.eventId.isEmpty) Left(new RuntimeException("eventId required"))
      else if (v.payment.amount.value <= 0) Left(new RuntimeException("amount must be positive"))
      else if (!v.payment.amount.currency.matches("[A-Z]{3}")) Left(new RuntimeException("invalid currency"))
      else Right(())
    }
  }

  "Validator" should {
    "reject missing required fields" in {
      // Verify validators can reject missing required fields.
      val validator = new BasicValidator
      val invalid = validEvent.copy(eventId = "")
      validator.validate(invalid).isLeft shouldBe true
    }

    "reject invalid currency codes" in {
      // Verify validators can reject invalid currency codes.
      val validator = new BasicValidator
      val invalid = validEvent.copy(payment = validEvent.payment.copy(amount = Amount(1299, "usd")))
      validator.validate(invalid).isLeft shouldBe true
    }

    "reject non-positive amount values" in {
      // Verify validators can reject non-positive amounts.
      val validator = new BasicValidator
      val invalid = validEvent.copy(payment = validEvent.payment.copy(amount = Amount(0, "USD")))
      validator.validate(invalid).isLeft shouldBe true
    }

    "accept valid payloads" in {
      // Verify validators can accept valid payloads.
      val validator = new BasicValidator
      validator.validate(validEvent).isRight shouldBe true
    }
  }
}

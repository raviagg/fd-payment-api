// Unit test file.
package com.fd.payment.impl.ports

import com.fd.payment.interfaces.domain._
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

/** Unit tests for PaymentEventValidator validation rules. */
final class PaymentEventValidatorSpec extends AnyWordSpec with Matchers {
  private def validEvent: PaymentEvent =
    PaymentEvent(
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

  "PaymentEventValidator" should {
    "reject missing required fields" in {
      // Verify required fields are enforced.
      val validator = new PaymentEventValidator
      validator.validate(validEvent.copy(eventId = "")).isLeft shouldBe true
      validator.validate(validEvent.copy(eventType = "")).isLeft shouldBe true
      validator.validate(validEvent.copy(occurredAt = "")).isLeft shouldBe true
      validator.validate(validEvent.copy(merchant = validEvent.merchant.copy(merchantId = ""))).isLeft shouldBe true
      validator.validate(validEvent.copy(payment = validEvent.payment.copy(paymentId = ""))).isLeft shouldBe true
      validator.validate(validEvent.copy(metadata = validEvent.metadata.copy(sourceSystem = ""))).isLeft shouldBe true
    }

    "reject invalid amount and currency" in {
      // Verify amount and currency validation.
      val validator = new PaymentEventValidator
      validator.validate(validEvent.copy(payment = validEvent.payment.copy(amount = Amount(0, "USD")))).isLeft shouldBe true
      validator.validate(validEvent.copy(payment = validEvent.payment.copy(amount = Amount(10, "usd")))).isLeft shouldBe true
    }

    "accept valid payloads" in {
      // Verify a valid payload passes validation.
      val validator = new PaymentEventValidator
      validator.validate(validEvent).isRight shouldBe true
    }
  }
}

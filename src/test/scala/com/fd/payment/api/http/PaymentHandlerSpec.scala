// Unit test file.
package com.fd.payment.api.http

import com.fd.payment.impl.api.http.DefaultPaymentHandler
import com.fd.payment.impl.ports.PrometheusMetrics
import com.fd.payment.interfaces.domain._
import com.fd.payment.interfaces.ports.TraceProvider
import com.fd.payment.interfaces.service.{AcceptResult, PaymentService, ServiceError}
import io.prometheus.client.CollectorRegistry
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

/** Unit tests for DefaultPaymentHandler mapping behavior. */
final class PaymentHandlerSpec extends AnyWordSpec with Matchers {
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

  private final class TestService(result: Either[ServiceError, AcceptResult]) extends PaymentService {
    override def acceptEvent(event: PaymentEvent, traceId: String): Either[ServiceError, AcceptResult] = result
  }

  private final class TestTraceProvider(id: String) extends TraceProvider {
    override def traceId(): String = id
  }

  private def metrics = new PrometheusMetrics(new CollectorRegistry)

  "DefaultPaymentHandler.handleEvent" should {
    "map service validation error to 422 response body" in {
      // Verify validation errors are mapped to 422 semantics and error payload.
      val service = new TestService(
        Left(ServiceError.Validation("invalid payload", List(com.fd.payment.interfaces.service.FieldError("payment.amount", "missing")), "trc_1"))
      )
      val handler = new DefaultPaymentHandler(service, metrics, new TestTraceProvider("trc_1"))

      handler.handleEvent(sampleEvent) match {
        case Left(err) =>
          err.status shouldBe "REJECTED"
          err.error.code shouldBe "VALIDATION_ERROR"
          err.error.message should include("invalid")
          err.error.details.head.field shouldBe "payment.amount"
          err.traceId shouldBe "trc_1"
        case other => fail(s"unexpected result: $other")
      }
    }

    "map rate-limit error to 429 response body" in {
      // Verify rate-limited requests map to 429 semantics.
      val service = new TestService(Left(ServiceError.RateLimited(1000L, "trc_2")))
      val handler = new DefaultPaymentHandler(service, metrics, new TestTraceProvider("trc_2"))

      handler.handleEvent(sampleEvent) match {
        case Left(err) =>
          err.status shouldBe "RETRYABLE_FAILURE"
          err.error.code shouldBe "RATE_LIMITED"
          err.traceId shouldBe "trc_2"
        case other => fail(s"unexpected result: $other")
      }
    }

    "map publish failure to 503 response body" in {
      // Verify Kafka publish failures map to 503 semantics.
      val service = new TestService(Left(ServiceError.PublishFailed("kafka down", "trc_3")))
      val handler = new DefaultPaymentHandler(service, metrics, new TestTraceProvider("trc_3"))

      handler.handleEvent(sampleEvent) match {
        case Left(err) =>
          err.status shouldBe "RETRYABLE_FAILURE"
          err.error.code shouldBe "PUBLISH_FAILED"
          err.error.message should include("kafka")
          err.traceId shouldBe "trc_3"
        case other => fail(s"unexpected result: $other")
      }
    }

    "return 202 body on successful accept" in {
      // Verify successful service result maps to 202 response payload.
      val service = new TestService(
        Right(AcceptResult("evt_123", "fraud.payment.events.v1", "m_1", "2026-03-10T10:15:30Z", "trc_1"))
      )
      val handler = new DefaultPaymentHandler(service, metrics, new TestTraceProvider("trc_1"))

      handler.handleEvent(sampleEvent) match {
        case Right(ok) =>
          ok.status shouldBe "ACCEPTED"
          ok.eventId shouldBe "evt_123"
          ok.topic shouldBe "fraud.payment.events.v1"
          ok.partitionKey shouldBe "m_1"
          ok.traceId shouldBe "trc_1"
        case other => fail(s"unexpected result: $other")
      }
    }
  }
}

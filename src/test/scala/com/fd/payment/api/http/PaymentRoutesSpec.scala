// Unit test file.
package com.fd.payment.impl.api.http

import cats.effect.IO
import cats.effect.unsafe.implicits.global
import com.fd.payment.impl.domain.JsonCodecs._
import com.fd.payment.interfaces.api.http.PaymentHandler
import com.fd.payment.interfaces.domain._
import io.circe.syntax._
import org.http4s.{Method, Request, Status, Uri}
import org.http4s.circe._
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

/** Unit tests for PaymentRoutes status mapping and HTTP behavior. */
final class PaymentRoutesSpec extends AnyWordSpec with Matchers {
  private val sampleEvent = PaymentEvent(
    eventId = "evt_1",
    eventType = "PAYMENT_AUTHORIZED",
    occurredAt = "2026-03-10T10:15:00Z",
    merchant = Merchant("m_1", "Acme", "5732", "US"),
    payment = Payment(
      paymentId = "p_1",
      orderId = "o_1",
      amount = Amount(1299, "USD"),
      method = com.fd.payment.interfaces.domain.Method("CARD", "411111", "4242")
    ),
    customer = Customer("c_1", "hash", "198.51.100.10", "dev_1"),
    metadata = EventMetadata("WEB", "checkout")
  )

  "PaymentRoutes.toStatus" should {
    "map VALIDATION_ERROR to 422" in {
      // Verify validation errors map to 422.
      val routes = new PaymentRoutes(new TestHandler)
      val err = ErrorResponse("REJECTED", ErrorDetail("VALIDATION_ERROR", "x", Nil), "trc")
      routes.toStatus(err).code shouldBe 422
    }

    "map RATE_LIMITED to 429" in {
      // Verify rate limit errors map to 429.
      val routes = new PaymentRoutes(new TestHandler)
      val err = ErrorResponse("RETRYABLE_FAILURE", ErrorDetail("RATE_LIMITED", "x", Nil), "trc")
      routes.toStatus(err).code shouldBe 429
    }

    "map PUBLISH_FAILED to 503" in {
      // Verify publish failures map to 503.
      val routes = new PaymentRoutes(new TestHandler)
      val err = ErrorResponse("RETRYABLE_FAILURE", ErrorDetail("PUBLISH_FAILED", "x", Nil), "trc")
      routes.toStatus(err).code shouldBe 503
    }

    "map unknown errors to 400" in {
      // Verify unknown errors map to 400.
      val routes = new PaymentRoutes(new TestHandler)
      val err = ErrorResponse("REJECTED", ErrorDetail("UNKNOWN", "x", Nil), "trc")
      routes.toStatus(err).code shouldBe 400
    }
  }

  "PaymentRoutes.routes" should {
    "return 202 on successful accept" in {
      // Verify HTTP 202 for successful handler response.
      val handler = new TestHandler
      val routes = new PaymentRoutes(handler).routes.orNotFound
      val req = Request[IO](Method.POST, Uri.unsafeFromString("/v1/payments/events")).withEntity(sampleEvent.asJson)
      val resp = routes.run(req).unsafeRunSync()
      resp.status shouldBe Status.Accepted
    }

    "return 422 on validation error" in {
      // Verify HTTP 422 when handler returns validation error.
      val handler = new TestHandler {
        override def handleEvent(event: PaymentEvent): Either[ErrorResponse, AcceptResponse] =
          Left(ErrorResponse("REJECTED", ErrorDetail("VALIDATION_ERROR", "x", Nil), "trc"))
      }
      val routes = new PaymentRoutes(handler).routes.orNotFound
      val req = Request[IO](Method.POST, Uri.unsafeFromString("/v1/payments/events")).withEntity(sampleEvent.asJson)
      val resp = routes.run(req).unsafeRunSync()
      resp.status shouldBe Status.UnprocessableEntity
    }

    "return 429 on rate-limited error" in {
      // Verify HTTP 429 when handler returns rate-limited error.
      val handler = new TestHandler {
        override def handleEvent(event: PaymentEvent): Either[ErrorResponse, AcceptResponse] =
          Left(ErrorResponse("RETRYABLE_FAILURE", ErrorDetail("RATE_LIMITED", "x", Nil), "trc"))
      }
      val routes = new PaymentRoutes(handler).routes.orNotFound
      val req = Request[IO](Method.POST, Uri.unsafeFromString("/v1/payments/events")).withEntity(sampleEvent.asJson)
      val resp = routes.run(req).unsafeRunSync()
      resp.status shouldBe Status.TooManyRequests
    }

    "return 503 on publish failure" in {
      // Verify HTTP 503 when handler returns publish failure.
      val handler = new TestHandler {
        override def handleEvent(event: PaymentEvent): Either[ErrorResponse, AcceptResponse] =
          Left(ErrorResponse("RETRYABLE_FAILURE", ErrorDetail("PUBLISH_FAILED", "x", Nil), "trc"))
      }
      val routes = new PaymentRoutes(handler).routes.orNotFound
      val req = Request[IO](Method.POST, Uri.unsafeFromString("/v1/payments/events")).withEntity(sampleEvent.asJson)
      val resp = routes.run(req).unsafeRunSync()
      resp.status shouldBe Status.ServiceUnavailable
    }

    "return 400 on unknown error code" in {
      // Verify HTTP 400 when handler returns unknown error code.
      val handler = new TestHandler {
        override def handleEvent(event: PaymentEvent): Either[ErrorResponse, AcceptResponse] =
          Left(ErrorResponse("REJECTED", ErrorDetail("SOMETHING_ELSE", "x", Nil), "trc"))
      }
      val routes = new PaymentRoutes(handler).routes.orNotFound
      val req = Request[IO](Method.POST, Uri.unsafeFromString("/v1/payments/events")).withEntity(sampleEvent.asJson)
      val resp = routes.run(req).unsafeRunSync()
      resp.status shouldBe Status.BadRequest
    }
  }

  private class TestHandler extends PaymentHandler {
    override def handleEvent(event: PaymentEvent): Either[ErrorResponse, AcceptResponse] =
      Right(AcceptResponse("ACCEPTED", event.eventId, "topic", "m_1", "2026-03-10T10:15:30Z", "trc"))
  }
}

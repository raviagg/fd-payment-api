// Unit test file.
package com.fd.payment.service

import com.fd.payment.impl.ports.PrometheusMetrics
import com.fd.payment.impl.service.DefaultPaymentService
import com.fd.payment.interfaces.config.Config
import com.fd.payment.interfaces.domain._
import com.fd.payment.interfaces.ports._
import com.fd.payment.interfaces.service.{AcceptResult, ServiceError}
import io.prometheus.client.CollectorRegistry
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

import java.time.Instant
import scala.concurrent.duration._

/** Unit tests for DefaultPaymentService behavior. */
final class PaymentServiceSpec extends AnyWordSpec with Matchers {
  private val fixedTime = Instant.parse("2026-03-10T10:15:30Z")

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

  private final class TestValidator(result: Either[Throwable, Unit]) extends Validator[PaymentEvent] {
    override def validate(v: PaymentEvent): Either[Throwable, Unit] = result
  }

  private final class TestRateLimiter(result: Either[Throwable, Allowance]) extends RateLimiter {
    override def allow(key: String, cost: Long): Either[Throwable, Allowance] = result
  }

  private final class TestPublisher extends EventPublisher {
    var publishCalls: Int = 0
    var lastKey: Option[String] = None
    var lastHeaders: Map[String, String] = Map.empty
    var lastEvent: Option[PaymentEvent] = None
    var nextResult: Either[Throwable, Unit] = Right(())

    override def publish(key: String, event: PaymentEvent, headers: Map[String, String]): Either[Throwable, Unit] = {
      publishCalls += 1
      lastKey = Some(key)
      lastHeaders = headers
      lastEvent = Some(event)
      nextResult
    }
  }

  private final class TestClock extends Clock {
    override def nowUTC(): Instant = fixedTime
  }

  private final class TestTraceProvider(id: String) extends TraceProvider {
    override def traceId(): String = id
  }

  private def metrics: Metrics = new PrometheusMetrics(new CollectorRegistry)

  "DefaultPaymentService.acceptEvent" should {
    "return Validation error when payload validation fails" in {
      // Verify validation errors are surfaced as ServiceError.Validation.
      val service = new DefaultPaymentService(
        config = Config("dev", "0.0.0.0", 8080, "localhost:9092", "fraud.payment.events.v1", 1000, 5000),
        validator = new TestValidator(Left(new RuntimeException("invalid"))),
        rateLimiter = new TestRateLimiter(Right(Allowance(allowed = true, 0.seconds))),
        publisher = new TestPublisher,
        clock = new TestClock,
        traceProvider = new TestTraceProvider("trc_1"),
        metrics = metrics
      )

      service.acceptEvent(sampleEvent, "trc_1") match {
        case Left(ServiceError.Validation(msg, _, traceId)) =>
          msg should include("invalid")
          traceId shouldBe "trc_1"
        case other => fail(s"unexpected result: $other")
      }
    }

    "return RateLimited when throughput limit is exceeded" in {
      // Verify rate limiting results in ServiceError.RateLimited.
      val service = new DefaultPaymentService(
        config = Config("dev", "0.0.0.0", 8080, "localhost:9092", "fraud.payment.events.v1", 1000, 5000),
        validator = new TestValidator(Right(())),
        rateLimiter = new TestRateLimiter(Right(Allowance(allowed = false, 2.seconds))),
        publisher = new TestPublisher,
        clock = new TestClock,
        traceProvider = new TestTraceProvider("trc_1"),
        metrics = metrics
      )

      service.acceptEvent(sampleEvent, "trc_1") match {
        case Left(ServiceError.RateLimited(ms, traceId)) =>
          ms shouldBe 2000L
          traceId shouldBe "trc_1"
        case other => fail(s"unexpected result: $other")
      }
    }

    "return PublishFailed when Kafka publish fails" in {
      // Verify publish failures propagate as ServiceError.PublishFailed.
      val publisher = new TestPublisher
      publisher.nextResult = Left(new RuntimeException("kafka down"))

      val service = new DefaultPaymentService(
        config = Config("dev", "0.0.0.0", 8080, "localhost:9092", "fraud.payment.events.v1", 1000, 5000),
        validator = new TestValidator(Right(())),
        rateLimiter = new TestRateLimiter(Right(Allowance(allowed = true, 0.seconds))),
        publisher = publisher,
        clock = new TestClock,
        traceProvider = new TestTraceProvider("trc_1"),
        metrics = metrics
      )

      service.acceptEvent(sampleEvent, "trc_1") match {
        case Left(ServiceError.PublishFailed(msg, traceId)) =>
          msg should include("kafka down")
          traceId shouldBe "trc_1"
        case other => fail(s"unexpected result: $other")
      }
    }

    "return PublishFailed when rate limiter errors" in {
      // Verify rate limiter errors map to PublishFailed.
      val service = new DefaultPaymentService(
        config = Config("dev", "0.0.0.0", 8080, "localhost:9092", "fraud.payment.events.v1", 1000, 5000),
        validator = new TestValidator(Right(())),
        rateLimiter = new TestRateLimiter(Left(new RuntimeException("rl error"))),
        publisher = new TestPublisher,
        clock = new TestClock,
        traceProvider = new TestTraceProvider("trc_1"),
        metrics = metrics
      )

      service.acceptEvent(sampleEvent, "trc_1") match {
        case Left(ServiceError.PublishFailed(msg, _)) => msg should include("rl error")
        case other => fail(s"unexpected result: $other")
      }
    }

    "return AcceptResult on successful publish" in {
      // Verify successful publish returns AcceptResult.
      val service = new DefaultPaymentService(
        config = Config("dev", "0.0.0.0", 8080, "localhost:9092", "fraud.payment.events.v1", 1000, 5000),
        validator = new TestValidator(Right(())),
        rateLimiter = new TestRateLimiter(Right(Allowance(allowed = true, 0.seconds))),
        publisher = new TestPublisher,
        clock = new TestClock,
        traceProvider = new TestTraceProvider("trc_1"),
        metrics = metrics
      )

      service.acceptEvent(sampleEvent, "trc_1") match {
        case Right(result) =>
          result.eventId shouldBe "evt_123"
          result.topic shouldBe "fraud.payment.events.v1"
          result.partitionKey shouldBe "m_1"
          result.receivedAt shouldBe fixedTime.toString
          result.traceId shouldBe "trc_1"
        case other => fail(s"unexpected result: $other")
      }
    }

    "use merchantId as Kafka partition key" in {
      // Verify partition key uses merchantId.
      val publisher = new TestPublisher
      val service = new DefaultPaymentService(
        config = Config("dev", "0.0.0.0", 8080, "localhost:9092", "fraud.payment.events.v1", 1000, 5000),
        validator = new TestValidator(Right(())),
        rateLimiter = new TestRateLimiter(Right(Allowance(allowed = true, 0.seconds))),
        publisher = publisher,
        clock = new TestClock,
        traceProvider = new TestTraceProvider("trc_1"),
        metrics = metrics
      )

      service.acceptEvent(sampleEvent, "trc_1")
      publisher.lastKey shouldBe Some("m_1")
    }

    "include required Kafka headers (event_id, event_type, trace_id, schema_version, produced_at)" in {
      // Verify required headers are set on publish.
      val publisher = new TestPublisher
      val service = new DefaultPaymentService(
        config = Config("dev", "0.0.0.0", 8080, "localhost:9092", "fraud.payment.events.v1", 1000, 5000),
        validator = new TestValidator(Right(())),
        rateLimiter = new TestRateLimiter(Right(Allowance(allowed = true, 0.seconds))),
        publisher = publisher,
        clock = new TestClock,
        traceProvider = new TestTraceProvider("trc_1"),
        metrics = metrics
      )

      service.acceptEvent(sampleEvent, "trc_1")
      publisher.lastHeaders.keySet shouldBe Set(
        "event_id",
        "event_type",
        "trace_id",
        "schema_version",
        "produced_at"
      )
    }

    "avoid calling publisher when rate-limited" in {
      // Verify publisher is not called when rate limited.
      val publisher = new TestPublisher
      val service = new DefaultPaymentService(
        config = Config("dev", "0.0.0.0", 8080, "localhost:9092", "fraud.payment.events.v1", 1000, 5000),
        validator = new TestValidator(Right(())),
        rateLimiter = new TestRateLimiter(Right(Allowance(allowed = false, 1.second))),
        publisher = publisher,
        clock = new TestClock,
        traceProvider = new TestTraceProvider("trc_1"),
        metrics = metrics
      )

      service.acceptEvent(sampleEvent, "trc_1")
      publisher.publishCalls shouldBe 0
    }

    "produce traceId consistently across response and headers" in {
      // Verify traceId is reflected in response and headers.
      val publisher = new TestPublisher
      val service = new DefaultPaymentService(
        config = Config("dev", "0.0.0.0", 8080, "localhost:9092", "fraud.payment.events.v1", 1000, 5000),
        validator = new TestValidator(Right(())),
        rateLimiter = new TestRateLimiter(Right(Allowance(allowed = true, 0.seconds))),
        publisher = publisher,
        clock = new TestClock,
        traceProvider = new TestTraceProvider("trc_abc"),
        metrics = metrics
      )

      service.acceptEvent(sampleEvent, "trc_abc") match {
        case Right(result) =>
          publisher.lastHeaders.get("trace_id") shouldBe Some(result.traceId)
        case other => fail(s"unexpected result: $other")
      }
    }

    "generate traceId when missing" in {
      // Verify service generates a traceId if none is provided.
      val publisher = new TestPublisher
      val service = new DefaultPaymentService(
        config = Config("dev", "0.0.0.0", 8080, "localhost:9092", "fraud.payment.events.v1", 1000, 5000),
        validator = new TestValidator(Right(())),
        rateLimiter = new TestRateLimiter(Right(Allowance(allowed = true, 0.seconds))),
        publisher = publisher,
        clock = new TestClock,
        traceProvider = new TestTraceProvider("generated"),
        metrics = metrics
      )

      service.acceptEvent(sampleEvent, "") match {
        case Right(result) => result.traceId shouldBe "generated"
        case other => fail(s"unexpected result: $other")
      }
    }
  }
}

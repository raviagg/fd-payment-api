package com.fd.payment.impl.service

import com.fd.payment.interfaces.config.Config
import com.fd.payment.interfaces.domain.PaymentEvent
import com.fd.payment.interfaces.ports.{Clock, EventPublisher, Metrics, RateLimiter, TraceProvider, Validator}
import com.fd.payment.interfaces.service.{AcceptResult, PaymentService, ServiceError}
import org.slf4j.LoggerFactory

/** Minimal service implementation to enable unit test development.
  *
  * This is intentionally lightweight and will evolve with concrete integrations.
  */
final class DefaultPaymentService(
  config: Config,
  validator: Validator[PaymentEvent],
  rateLimiter: RateLimiter,
  publisher: EventPublisher,
  clock: Clock,
  traceProvider: TraceProvider,
  metrics: Metrics
) extends PaymentService {
  private val logger = LoggerFactory.getLogger(getClass)

  /**
    * Validate, rate-limit, and publish the event.
    *
    * @param event incoming payment event
    * @param traceId correlation identifier for the request lifecycle
    * @return either a ServiceError or a successful AcceptResult
    */
  override def acceptEvent(event: PaymentEvent, traceId: String): Either[ServiceError, AcceptResult] = {
    val start = System.nanoTime()
    val resolvedTraceId = if (traceId.nonEmpty) traceId else traceProvider.traceId()
    val endpoint = "/v1/payments/events"

    logger.info("payment_event.accept.start traceId={} eventId={} eventType={}", resolvedTraceId, event.eventId, event.eventType)

    validator
      .validate(event)
      .left
      .map { err =>
        logger.warn("payment_event.accept.validation_failed traceId={} error={}", resolvedTraceId, err.getMessage)
        metrics.recordValidationFailure(endpoint)
        ServiceError.Validation(message = err.getMessage, fields = Nil, traceId = resolvedTraceId)
      }
      .flatMap { _ =>
        rateLimiter
          .allow(key = "global", cost = 1)
          .left
          .map { err =>
            logger.error("payment_event.accept.rate_limiter_error traceId={} error={}", resolvedTraceId, err.getMessage)
            ServiceError.PublishFailed(err.getMessage, resolvedTraceId)
          }
          .flatMap { allowance =>
            if (!allowance.allowed) {
              logger.warn("payment_event.accept.rate_limited traceId={} retryAfterMs={}", resolvedTraceId, allowance.retryAfter.toMillis)
              metrics.recordRateLimited(endpoint)
              Left(ServiceError.RateLimited(allowance.retryAfter.toMillis, resolvedTraceId))
            } else {
              val producedAt = clock.nowUTC().toString
              val headers = Map(
                "event_id" -> event.eventId,
                "event_type" -> event.eventType,
                "trace_id" -> resolvedTraceId,
                "schema_version" -> "1",
                "produced_at" -> producedAt
              )
              val partitionKey = event.merchant.merchantId
              val pubStart = System.nanoTime()

              publisher
                .publish(partitionKey, event, headers)
                .left
                .map { err =>
                  val pubMs = (System.nanoTime() - pubStart) / 1000000
                  metrics.recordPublish("failure", pubMs)
                  logger.error("payment_event.publish.failed traceId={} eventId={} error={} durationMs={}", resolvedTraceId, event.eventId, err.getMessage, pubMs)
                  ServiceError.PublishFailed(err.getMessage, resolvedTraceId)
                }
                .map { _ =>
                  val pubMs = (System.nanoTime() - pubStart) / 1000000
                  metrics.recordPublish("success", pubMs)
                  val result = AcceptResult(
                    eventId = event.eventId,
                    topic = config.kafkaTopic,
                    partitionKey = partitionKey,
                    receivedAt = producedAt,
                    traceId = resolvedTraceId
                  )
                  val totalMs = (System.nanoTime() - start) / 1000000
                  logger.info("payment_event.accept.success traceId={} eventId={} durationMs={}", resolvedTraceId, event.eventId, totalMs)
                  result
                }
            }
          }
      }
  }
}

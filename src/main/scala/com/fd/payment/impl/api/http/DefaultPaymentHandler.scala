package com.fd.payment.impl.api.http

import com.fd.payment.interfaces.api.http.PaymentHandler
import com.fd.payment.interfaces.domain.{AcceptResponse, ErrorDetail, ErrorField, ErrorResponse, PaymentEvent}
import com.fd.payment.interfaces.ports.{Metrics, TraceProvider}
import com.fd.payment.interfaces.service.{PaymentService, ServiceError}
import org.slf4j.LoggerFactory

/** Minimal handler implementation to map service results into API responses. */
final class DefaultPaymentHandler(service: PaymentService, metrics: Metrics, traceProvider: TraceProvider) extends PaymentHandler {
  private val logger = LoggerFactory.getLogger(getClass)

  /**
    * Map a service result into API response shapes.
    *
    * @param event parsed payment event
    * @return error or success response payload
    */
  override def handleEvent(event: PaymentEvent): Either[ErrorResponse, AcceptResponse] = {
    val start = System.nanoTime()
    val endpoint = "/v1/payments/events"
    val traceId = traceProvider.traceId()

    logger.info("http.request.start endpoint={} eventId={} eventType={} traceId={}", endpoint, event.eventId, event.eventType, traceId)

    service.acceptEvent(event, traceId) match {
      case Right(result) =>
        val durationMs = (System.nanoTime() - start) / 1000000
        metrics.recordHttpRequest(endpoint, "202", durationMs)
        logger.info("http.request.success endpoint={} status=202 durationMs={} traceId={}", endpoint, durationMs, result.traceId)
        Right(
          AcceptResponse(
            status = "ACCEPTED",
            eventId = result.eventId,
            topic = result.topic,
            partitionKey = result.partitionKey,
            receivedAt = result.receivedAt,
            traceId = result.traceId
          )
        )
      case Left(err) =>
        val (status, code, message, details, httpStatus) = err match {
          case ServiceError.Validation(msg, fields, _) =>
            ("REJECTED", "VALIDATION_ERROR", msg, fields.map(f => ErrorField(f.field, f.issue)), "422")
          case ServiceError.RateLimited(_, _) =>
            ("RETRYABLE_FAILURE", "RATE_LIMITED", "Configured throughput exceeded", Nil, "429")
          case ServiceError.PublishFailed(msg, _) =>
            ("RETRYABLE_FAILURE", "PUBLISH_FAILED", msg, Nil, "503")
        }
        val durationMs = (System.nanoTime() - start) / 1000000
        metrics.recordHttpRequest(endpoint, httpStatus, durationMs)
        logger.warn("http.request.failure endpoint={} status={} durationMs={} traceId={} code={}", endpoint, httpStatus, durationMs, err.traceId, code)
        Left(
          ErrorResponse(
            status = status,
            error = ErrorDetail(code = code, message = message, details = details),
            traceId = err.traceId
          )
        )
    }
  }
}

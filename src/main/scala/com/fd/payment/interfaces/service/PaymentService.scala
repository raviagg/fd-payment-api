package com.fd.payment.interfaces.service

import com.fd.payment.interfaces.domain.PaymentEvent

/** Service boundary for accepting a payment event and publishing it to Kafka. */
trait PaymentService {
  /**
    * Validate, rate-limit, and publish the event.
    *
    * @param event incoming payment event
    * @param traceId correlation identifier for the request lifecycle
    * @return either a ServiceError or a successful AcceptResult
    */
  def acceptEvent(event: PaymentEvent, traceId: String): Either[ServiceError, AcceptResult]
}

/** Successful service-layer result returned to the HTTP handler. */
final case class AcceptResult(
  /** Event identifier from the request. */
  eventId: String,
  /** Kafka topic selected for the event. */
  topic: String,
  /** Partition key used in Kafka. */
  partitionKey: String,
  /** Timestamp when the event was accepted. */
  receivedAt: String,
  /** Correlation identifier for tracing. */
  traceId: String
)

/** Service-layer error types that map to HTTP responses. */
sealed trait ServiceError {
  /** Correlation identifier for tracing error responses. */
  def traceId: String
}
object ServiceError {
  /** Validation errors from request payload checks. */
  final case class Validation(message: String, fields: List[FieldError], traceId: String) extends ServiceError
  /** Rate limit exceeded; includes retry delay in milliseconds. */
  final case class RateLimited(retryAfterMillis: Long, traceId: String) extends ServiceError
  /** Failure to publish event to Kafka. */
  final case class PublishFailed(message: String, traceId: String) extends ServiceError
}

/** Field-level validation issue in the service layer. */
final case class FieldError(field: String, issue: String)

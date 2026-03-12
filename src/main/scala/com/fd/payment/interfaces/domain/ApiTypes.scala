package com.fd.payment.interfaces.domain

/** Successful acceptance response returned by the API. */
final case class AcceptResponse(
  /** High-level status string (e.g., ACCEPTED). */
  status: String,
  /** Event identifier from the request. */
  eventId: String,
  /** Kafka topic where the event will be published. */
  topic: String,
  /** Partition key used for Kafka ordering. */
  partitionKey: String,
  /** Timestamp when the request was accepted. */
  receivedAt: String,
  /** Correlation identifier for tracing. */
  traceId: String
)

/** Error response envelope returned by the API. */
final case class ErrorResponse(
  /** High-level status string (e.g., REJECTED). */
  status: String,
  /** Machine-readable error details. */
  error: ErrorDetail,
  /** Correlation identifier for tracing. */
  traceId: String
)

/** Error code, message, and optional field-level details. */
final case class ErrorDetail(
  /** Error code for programmatic handling. */
  code: String,
  /** Human-readable error description. */
  message: String,
  /** Optional field-level validation errors. */
  details: List[ErrorField]
)

/** Field-level validation error description. */
final case class ErrorField(
  /** Field path that failed validation. */
  field: String,
  /** Reason for failure. */
  issue: String
)

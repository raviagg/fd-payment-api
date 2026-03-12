package com.fd.payment.interfaces.ports

/** Port for recording service metrics. */
trait Metrics {
  /**
    * Record an HTTP request with status and latency.
    *
    * @param endpoint logical endpoint name (e.g., /v1/payments/events)
    * @param status HTTP status code
    * @param durationMs request latency in milliseconds
    */
  def recordHttpRequest(endpoint: String, status: String, durationMs: Long): Unit

  /**
    * Record a validation failure event.
    *
    * @param endpoint logical endpoint name
    */
  def recordValidationFailure(endpoint: String): Unit

  /**
    * Record a rate limit rejection event.
    *
    * @param endpoint logical endpoint name
    */
  def recordRateLimited(endpoint: String): Unit

  /**
    * Record an external publish outcome with latency.
    *
    * @param result outcome label (success|failure)
    * @param durationMs publish latency in milliseconds
    */
  def recordPublish(result: String, durationMs: Long): Unit
}

package com.fd.payment.impl.ports

import com.fd.payment.interfaces.ports.Metrics
import io.prometheus.client.{CollectorRegistry, Counter, Summary}
import io.prometheus.client.hotspot.DefaultExports

/** Prometheus-based metrics recorder. */
final class PrometheusMetrics(registry: CollectorRegistry = CollectorRegistry.defaultRegistry) extends Metrics {
  DefaultExports.initialize()

  private val httpRequests: Counter = Counter
    .build()
    .name("fd_payment_api_http_requests_total")
    .help("Total HTTP requests")
    .labelNames("endpoint", "status")
    .register(registry)

  private val httpLatency: Summary = Summary
    .build()
    .name("fd_payment_api_http_request_duration_ms")
    .help("HTTP request duration in milliseconds")
    .labelNames("endpoint")
    .register(registry)

  private val validationFailures: Counter = Counter
    .build()
    .name("fd_payment_api_validation_failures_total")
    .help("Total validation failures")
    .labelNames("endpoint")
    .register(registry)

  private val rateLimited: Counter = Counter
    .build()
    .name("fd_payment_api_rate_limited_total")
    .help("Total rate-limited requests")
    .labelNames("endpoint")
    .register(registry)

  private val publishLatency: Summary = Summary
    .build()
    .name("fd_payment_api_publish_duration_ms")
    .help("Kafka publish duration in milliseconds")
    .labelNames("result")
    .register(registry)

  override def recordHttpRequest(endpoint: String, status: String, durationMs: Long): Unit = {
    httpRequests.labels(endpoint, status).inc()
    httpLatency.labels(endpoint).observe(durationMs.toDouble)
  }

  override def recordValidationFailure(endpoint: String): Unit =
    validationFailures.labels(endpoint).inc()

  override def recordRateLimited(endpoint: String): Unit =
    rateLimited.labels(endpoint).inc()

  override def recordPublish(result: String, durationMs: Long): Unit =
    publishLatency.labels(result).observe(durationMs.toDouble)
}

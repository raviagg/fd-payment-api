// Unit test file.
package com.fd.payment.impl.ports

import io.prometheus.client.CollectorRegistry
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

/** Unit tests for PrometheusMetrics recording methods. */
final class PrometheusMetricsSpec extends AnyWordSpec with Matchers {
  "PrometheusMetrics" should {
    "record http requests and durations" in {
      // Verify metrics methods can be invoked without errors.
      val metrics = new PrometheusMetrics(new CollectorRegistry)
      metrics.recordHttpRequest("/v1/payments/events", "202", 10)
      metrics.recordValidationFailure("/v1/payments/events")
      metrics.recordRateLimited("/v1/payments/events")
      metrics.recordPublish("success", 5)
      metrics.recordPublish("failure", 7)
      succeed
    }
  }
}

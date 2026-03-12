// Unit test file.
package com.fd.payment.impl.ports

import io.prometheus.client.CollectorRegistry
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

/** Unit tests for KafkaEventPublisher constructors. */
final class KafkaEventPublisherConstructorSpec extends AnyWordSpec with Matchers {
  "KafkaEventPublisher" should {
    "construct with bootstrap servers" in {
      // Verify constructor can be created with bootstrap servers.
      val metrics = new PrometheusMetrics(new CollectorRegistry)
      val publisher = new KafkaEventPublisher("localhost:9092", "topic-x", metrics)
      publisher should not be null
    }
  }
}

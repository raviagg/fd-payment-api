// Unit test file.
package com.fd.payment.impl.config

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

/** Unit tests for ConfigLoader loading behavior. */
final class ConfigLoaderSpec extends AnyWordSpec with Matchers {
  "ConfigLoader.loadFrom" should {
    "apply defaults when env values are missing" in {
      // Verify defaults are applied when env map is empty.
      val cfg = ConfigLoader.loadFrom(Map.empty)
      cfg.env shouldBe "dev"
      cfg.httpHost shouldBe "0.0.0.0"
      cfg.httpPort shouldBe 8080
      cfg.kafkaBootstrapServers shouldBe "localhost:9092"
      cfg.kafkaTopic shouldBe "fraud.payment.events.v1"
      cfg.rateLimitRps shouldBe 1000L
      cfg.maxThroughputRps shouldBe 5000L
    }

    "use provided env values when present" in {
      // Verify provided env values override defaults.
      val env = Map(
        "APP_ENV" -> "prod",
        "HTTP_HOST" -> "127.0.0.1",
        "HTTP_PORT" -> "9000",
        "KAFKA_BOOTSTRAP_SERVERS" -> "kafka:9092",
        "KAFKA_TOPIC" -> "topic-x",
        "RATE_LIMIT_RPS" -> "200",
        "MAX_THROUGHPUT_RPS" -> "1000"
      )

      val cfg = ConfigLoader.loadFrom(env)
      cfg.env shouldBe "prod"
      cfg.httpHost shouldBe "127.0.0.1"
      cfg.httpPort shouldBe 9000
      cfg.kafkaBootstrapServers shouldBe "kafka:9092"
      cfg.kafkaTopic shouldBe "topic-x"
      cfg.rateLimitRps shouldBe 200L
      cfg.maxThroughputRps shouldBe 1000L
    }
  }

  "ConfigLoader.load" should {
    "return a config without throwing" in {
      // Verify load() returns a Config using current environment.
      val cfg = ConfigLoader.load()
      cfg.httpPort should be > 0
      cfg.kafkaTopic.nonEmpty shouldBe true
    }
  }
}

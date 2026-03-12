package com.fd.payment.impl.config

import com.fd.payment.interfaces.config.Config

/** Loads configuration from environment variables with safe defaults. */
object ConfigLoader {
  /**
    * Load configuration from environment variables.
    *
    * @return Config with defaults applied for missing values
    */
  def load(): Config = {
    loadFrom(sys.env)
  }

  /**
    * Read an environment variable or return the default value.
    *
    * @param key env var name
    * @param default default value if env var is missing
    * @return resolved value
    */
  private def envOr(env: Map[String, String], key: String, default: String): String =
    env.getOrElse(key, default)

  /**
    * Load configuration from a provided map of environment values.
    *
    * @param env key-value map representing environment variables
    * @return Config with defaults applied for missing values
    */
  def loadFrom(env: Map[String, String]): Config = {
    Config(
      env = envOr(env, "APP_ENV", "dev"),
      httpHost = envOr(env, "HTTP_HOST", "0.0.0.0"),
      httpPort = envOr(env, "HTTP_PORT", "8080").toInt,
      kafkaBootstrapServers = envOr(env, "KAFKA_BOOTSTRAP_SERVERS", "localhost:9092"),
      kafkaTopic = envOr(env, "KAFKA_TOPIC", "fraud.payment.events.v1"),
      rateLimitRps = envOr(env, "RATE_LIMIT_RPS", "1000").toLong,
      maxThroughputRps = envOr(env, "MAX_THROUGHPUT_RPS", "5000").toLong
    )
  }
}

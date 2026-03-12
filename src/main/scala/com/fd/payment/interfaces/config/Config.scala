package com.fd.payment.interfaces.config

/** Centralized runtime configuration for the service. */
final case class Config(
  /** Environment name (e.g., dev, staging, prod). */
  env: String,
  /** HTTP listen host for the API server. */
  httpHost: String,
  /** HTTP listen port for the API server. */
  httpPort: Int,
  /** Kafka bootstrap servers (host:port, comma-separated). */
  kafkaBootstrapServers: String,
  /** Kafka topic for payment events. */
  kafkaTopic: String,
  /** Soft rate-limit in requests per second. */
  rateLimitRps: Long,
  /** Hard throughput limit in requests per second. */
  maxThroughputRps: Long
)

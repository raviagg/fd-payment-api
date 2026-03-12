package com.fd.payment.impl.api.http

import cats.effect.IO
import org.http4s.HttpRoutes
import org.http4s.dsl.io._
import io.prometheus.client.CollectorRegistry
import io.prometheus.client.exporter.common.TextFormat

import java.io.StringWriter

/** Exposes Prometheus metrics at /metrics. */
final class MetricsRoutes(registry: CollectorRegistry = CollectorRegistry.defaultRegistry) {
  private def scrape: String = {
    val writer = new StringWriter()
    TextFormat.write004(writer, registry.metricFamilySamples())
    writer.toString
  }

  val routes: HttpRoutes[IO] = HttpRoutes.of[IO] {
    case GET -> Root / "metrics" => Ok(scrape)
  }
}

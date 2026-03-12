package com.fd.payment

// $COVERAGE-OFF$

import cats.effect.{IO, IOApp}
import com.comcast.ip4s.{Host, Port}
import com.fd.payment.impl.api.http.{DefaultPaymentHandler, MetricsRoutes, PaymentRoutes}
import com.fd.payment.impl.config.ConfigLoader
import com.fd.payment.impl.ports.{KafkaEventPublisher, PaymentEventValidator, PrometheusMetrics, SystemClock, UUIDTraceProvider, WindowRateLimiter}
import com.fd.payment.impl.service.DefaultPaymentService
import org.http4s.ember.server.EmberServerBuilder
import org.http4s.server.Router

/** Application entrypoint for the payment API service. */
object Main extends IOApp.Simple {
  /**
    * Start the HTTP server and keep it running.
    *
    * @return IO that completes only on shutdown
    */
  override def run: IO[Unit] = {
    val config = ConfigLoader.load()

    val metrics = new PrometheusMetrics
    val validator = new PaymentEventValidator
    val rateLimiter = new WindowRateLimiter(config.maxThroughputRps)
    val clock = new SystemClock
    val traceProvider = new UUIDTraceProvider
    val publisher = new KafkaEventPublisher(config.kafkaBootstrapServers, config.kafkaTopic, metrics)

    val service = new DefaultPaymentService(
      config = config,
      validator = validator,
      rateLimiter = rateLimiter,
      publisher = publisher,
      clock = clock,
      traceProvider = traceProvider,
      metrics = metrics
    )

    val handler = new DefaultPaymentHandler(service, metrics, traceProvider)
    val apiRoutes = new PaymentRoutes(handler).routes
    val metricsRoutes = new MetricsRoutes().routes

    val host = Host.fromString(config.httpHost).getOrElse(Host.fromString("0.0.0.0").get)
    val port = Port.fromInt(config.httpPort).getOrElse(Port.fromInt(8080).get)

    val httpApp = Router(
      "/" -> apiRoutes,
      "/" -> metricsRoutes
    ).orNotFound

    EmberServerBuilder.default[IO]
      .withHost(host)
      .withPort(port)
      .withHttpApp(httpApp)
      .build
      .useForever
  }
}

// $COVERAGE-ON$

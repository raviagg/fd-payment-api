// Unit test file.
package com.fd.payment.impl.api.http

import cats.effect.IO
import cats.effect.unsafe.implicits.global
import io.prometheus.client.CollectorRegistry
import org.http4s.{Method, Request, Status, Uri}
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

/** Unit tests for MetricsRoutes. */
final class MetricsRoutesSpec extends AnyWordSpec with Matchers {
  "MetricsRoutes" should {
    "expose /metrics" in {
      // Verify the /metrics endpoint responds with HTTP 200.
      val routes = new MetricsRoutes(new CollectorRegistry).routes.orNotFound
      val req = Request[IO](Method.GET, Uri.unsafeFromString("/metrics"))
      val resp = routes.run(req).unsafeRunSync()
      resp.status shouldBe Status.Ok
    }
  }
}

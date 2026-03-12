package com.fd.payment.interfaces.api.http

import cats.effect.IO

/** HTTP route registration contract for the service. */
trait HttpRoutes {
  /**
    * Build http4s routes for the API.
    *
    * @return http4s routes
    */
  def routes: org.http4s.HttpRoutes[IO]
}

package com.fd.payment.impl.api.http

import cats.effect.IO
import com.fd.payment.impl.domain.JsonCodecs._
import com.fd.payment.interfaces.api.http.{HttpRoutes, PaymentHandler}
import com.fd.payment.interfaces.domain.{AcceptResponse, ErrorResponse, PaymentEvent}
import sttp.tapir._
import sttp.tapir.json.circe._
import sttp.tapir.server.http4s.Http4sServerInterpreter

/** Tapir-based HTTP routes for payment event ingestion. */
final class PaymentRoutes(handler: PaymentHandler) extends HttpRoutes {
  private implicit val merchantSchema: Schema[com.fd.payment.interfaces.domain.Merchant] = Schema.derived
  private implicit val amountSchema: Schema[com.fd.payment.interfaces.domain.Amount] = Schema.derived
  private implicit val methodSchema: Schema[com.fd.payment.interfaces.domain.Method] = Schema.derived
  private implicit val paymentSchema: Schema[com.fd.payment.interfaces.domain.Payment] = Schema.derived
  private implicit val customerSchema: Schema[com.fd.payment.interfaces.domain.Customer] = Schema.derived
  private implicit val metadataSchema: Schema[com.fd.payment.interfaces.domain.EventMetadata] = Schema.derived
  private implicit val paymentEventSchema: Schema[PaymentEvent] = Schema.derived

  private implicit val errorFieldSchema: Schema[com.fd.payment.interfaces.domain.ErrorField] = Schema.derived
  private implicit val errorDetailSchema: Schema[com.fd.payment.interfaces.domain.ErrorDetail] = Schema.derived
  private implicit val errorResponseSchema: Schema[ErrorResponse] = Schema.derived

  private implicit val acceptResponseSchema: Schema[AcceptResponse] = Schema.derived

  private val endpointDef = endpoint.post
    .in("v1" / "payments" / "events")
    .in(jsonBody[PaymentEvent])
    .errorOut(statusCode.and(jsonBody[ErrorResponse]))
    .out(statusCode.and(jsonBody[AcceptResponse]))

  /**
    * Convert error response payload to HTTP status code.
    *
    * @param err error response payload
    * @return HTTP status code
    */
  private[http] def toStatus(err: ErrorResponse): sttp.model.StatusCode = {
    err.error.code match {
      case "VALIDATION_ERROR" => sttp.model.StatusCode.UnprocessableEntity
      case "RATE_LIMITED" => sttp.model.StatusCode.TooManyRequests
      case "PUBLISH_FAILED" => sttp.model.StatusCode.ServiceUnavailable
      case _ => sttp.model.StatusCode.BadRequest
    }
  }

  /**
    * Build http4s routes for the payment event endpoint.
    *
    * @return http4s routes
    */
  override val routes: org.http4s.HttpRoutes[IO] = {
    val logic = endpointDef.serverLogic[IO] { event =>
      IO {
        handler.handleEvent(event) match {
          case Right(ok) => Right((sttp.model.StatusCode.Accepted, ok))
          case Left(err) => Left((toStatus(err), err))
        }
      }
    }

    Http4sServerInterpreter[IO]().toRoutes(logic)
  }
}

package com.fd.payment.impl.domain

import com.fd.payment.interfaces.domain._
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto._

/** Circe codecs for JSON serialization and deserialization. */
object JsonCodecs {
  implicit val merchantEncoder: Encoder[Merchant] = deriveEncoder
  implicit val merchantDecoder: Decoder[Merchant] = deriveDecoder

  implicit val amountEncoder: Encoder[Amount] = deriveEncoder
  implicit val amountDecoder: Decoder[Amount] = deriveDecoder

  implicit val methodEncoder: Encoder[Method] = deriveEncoder
  implicit val methodDecoder: Decoder[Method] = deriveDecoder

  implicit val paymentEncoder: Encoder[Payment] = deriveEncoder
  implicit val paymentDecoder: Decoder[Payment] = deriveDecoder

  implicit val customerEncoder: Encoder[Customer] = deriveEncoder
  implicit val customerDecoder: Decoder[Customer] = deriveDecoder

  implicit val metadataEncoder: Encoder[EventMetadata] = deriveEncoder
  implicit val metadataDecoder: Decoder[EventMetadata] = deriveDecoder

  implicit val paymentEventEncoder: Encoder[PaymentEvent] = deriveEncoder
  implicit val paymentEventDecoder: Decoder[PaymentEvent] = deriveDecoder

  implicit val errorFieldEncoder: Encoder[ErrorField] = deriveEncoder
  implicit val errorFieldDecoder: Decoder[ErrorField] = deriveDecoder

  implicit val errorDetailEncoder: Encoder[ErrorDetail] = deriveEncoder
  implicit val errorDetailDecoder: Decoder[ErrorDetail] = deriveDecoder

  implicit val errorResponseEncoder: Encoder[ErrorResponse] = deriveEncoder
  implicit val errorResponseDecoder: Decoder[ErrorResponse] = deriveDecoder

  implicit val acceptResponseEncoder: Encoder[AcceptResponse] = deriveEncoder
  implicit val acceptResponseDecoder: Decoder[AcceptResponse] = deriveDecoder
}

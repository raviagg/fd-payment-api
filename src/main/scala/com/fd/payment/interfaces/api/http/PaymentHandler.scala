package com.fd.payment.interfaces.api.http

import com.fd.payment.interfaces.domain.{AcceptResponse, ErrorResponse, PaymentEvent}

/** HTTP handler contract for the payment event endpoint. */
trait PaymentHandler {
  /**
    * Handle a payment event and return either an error or success response.
    *
    * @param event parsed payment event payload
    * @return ErrorResponse on failure or AcceptResponse on success
    */
  def handleEvent(event: PaymentEvent): Either[ErrorResponse, AcceptResponse]
}

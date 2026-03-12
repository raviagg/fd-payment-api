package com.fd.payment.impl.ports

import com.fd.payment.interfaces.domain.PaymentEvent
import com.fd.payment.interfaces.ports.Validator

/** Validates required fields and basic business constraints for PaymentEvent. */
final class PaymentEventValidator extends Validator[PaymentEvent] {
  /**
    * Apply required-field and basic format checks.
    *
    * @param v payment event to validate
    * @return Right(()) if valid or Left(error) if invalid
    */
  override def validate(v: PaymentEvent): Either[Throwable, Unit] = {
    val errors = collection.mutable.ListBuffer.empty[String]

    if (v.eventId.trim.isEmpty) errors += "eventId is required"
    if (v.eventType.trim.isEmpty) errors += "eventType is required"
    if (v.occurredAt.trim.isEmpty) errors += "occurredAt is required"
    if (v.merchant.merchantId.trim.isEmpty) errors += "merchant.merchantId is required"
    if (v.payment.paymentId.trim.isEmpty) errors += "payment.paymentId is required"
    if (v.payment.amount.value <= 0) errors += "payment.amount.value must be positive"
    if (!v.payment.amount.currency.matches("[A-Z]{3}")) errors += "payment.amount.currency must be ISO-4217"
    if (v.metadata.sourceSystem.trim.isEmpty) errors += "metadata.sourceSystem is required"

    if (errors.nonEmpty) Left(new RuntimeException(errors.mkString(", ")))
    else Right(())
  }
}

package com.fd.payment.interfaces.ports

import com.fd.payment.interfaces.domain.PaymentEvent

/** Port for publishing normalized events to Kafka (or equivalent broker). */
trait EventPublisher {
  /**
    * Publish a payment event to the broker.
    *
    * @param key partition key for ordering
    * @param event event payload to publish
    * @param headers message headers for traceability and metadata
    * @return Right(()) on success or Left(error) on failure
    */
  def publish(key: String, event: PaymentEvent, headers: Map[String, String]): Either[Throwable, Unit]
}

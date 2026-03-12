package com.fd.payment.interfaces.ports

/** Port for generating or forwarding correlation identifiers. */
trait TraceProvider {
  /**
    * Return a trace ID to be used in responses and Kafka headers.
    *
    * @return trace identifier string
    */
  def traceId(): String
}

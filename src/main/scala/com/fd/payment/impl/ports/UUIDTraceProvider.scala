package com.fd.payment.impl.ports

import com.fd.payment.interfaces.ports.TraceProvider
import java.util.UUID

/** Generates trace IDs using UUIDs. */
final class UUIDTraceProvider extends TraceProvider {
  /**
    * Create a new trace ID for correlation.
    *
    * @return trace identifier string
    */
  override def traceId(): String = s"trc_${UUID.randomUUID().toString.replace("-", "")}".take(32)
}

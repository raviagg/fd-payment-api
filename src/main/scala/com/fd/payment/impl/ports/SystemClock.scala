package com.fd.payment.impl.ports

import com.fd.payment.interfaces.ports.Clock
import java.time.Instant

/** System clock implementation. */
final class SystemClock extends Clock {
  /**
    * Current time in UTC.
    *
    * @return current UTC instant
    */
  override def nowUTC(): Instant = Instant.now()
}

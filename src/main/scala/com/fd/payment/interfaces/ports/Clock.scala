package com.fd.payment.interfaces.ports

import java.time.Instant

/** Port for time access to make time deterministic in tests. */
trait Clock {
  /**
    * Current time in UTC.
    *
    * @return current UTC instant
    */
  def nowUTC(): Instant
}

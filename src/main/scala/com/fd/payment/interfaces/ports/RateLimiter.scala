package com.fd.payment.interfaces.ports

import scala.concurrent.duration.FiniteDuration

/** Port for rate limiting based on a configurable throughput policy. */
trait RateLimiter {
  /**
    * Check if a request with the given cost can proceed.
    *
    * @param key identifier for the rate limit bucket
    * @param cost units to charge against the rate limit
    * @return allowance result or an error
    */
  def allow(key: String, cost: Long): Either[Throwable, Allowance]
}

/** Result of a rate limit check, including retry delay if not allowed. */
final case class Allowance(allowed: Boolean, retryAfter: FiniteDuration)

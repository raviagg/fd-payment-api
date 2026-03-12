package com.fd.payment.impl.ports

import com.fd.payment.interfaces.ports.{Allowance, RateLimiter}
import java.util.concurrent.atomic.AtomicLong
import scala.concurrent.duration._

/** Simple per-second fixed window rate limiter.
  *
  * This limiter is local to a single JVM instance and intended as a baseline.
  */
final class WindowRateLimiter(maxRps: Long) extends RateLimiter {
  private val windowStartSeconds = new AtomicLong(0L)
  private val windowCount = new AtomicLong(0L)

  /**
    * Check if the current second has remaining capacity.
    *
    * @param key identifier for the rate limit bucket
    * @param cost units to charge against the rate limit
    * @return allowance result or an error
    */
  override def allow(key: String, cost: Long): Either[Throwable, Allowance] = {
    val nowSeconds = System.currentTimeMillis() / 1000L
    val currentWindow = windowStartSeconds.get()

    if (currentWindow != nowSeconds && windowStartSeconds.compareAndSet(currentWindow, nowSeconds)) {
      windowCount.set(0L)
    }

    val updated = windowCount.addAndGet(cost)
    if (updated <= maxRps) {
      Right(Allowance(allowed = true, retryAfter = 0.seconds))
    } else {
      val retryAfter = (nowSeconds + 1L) * 1000L - System.currentTimeMillis()
      Right(Allowance(allowed = false, retryAfter = retryAfter.millis))
    }
  }
}

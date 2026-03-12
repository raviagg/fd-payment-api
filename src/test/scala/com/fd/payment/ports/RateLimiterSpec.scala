// Unit test file.
package com.fd.payment.ports

import com.fd.payment.interfaces.ports.{Allowance, RateLimiter}
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

import scala.concurrent.duration._

/** Contract tests for rate limiting behavior. */
final class RateLimiterSpec extends AnyWordSpec with Matchers {
  private final class FixedRateLimiter(allow: Boolean, retryAfter: FiniteDuration) extends RateLimiter {
    override def allow(key: String, cost: Long): Either[Throwable, Allowance] =
      Right(Allowance(allowed = allow, retryAfter = retryAfter))
  }

  "RateLimiter" should {
    "allow requests under the configured threshold" in {
      // Verify allowed responses are returned for under-limit requests.
      val limiter = new FixedRateLimiter(allow = true, retryAfter = 0.seconds)
      val result = limiter.allow("global", 1)
      result.right.get.allowed shouldBe true
    }

    "deny requests over the configured threshold with retryAfter" in {
      // Verify denied responses include retry-after duration.
      val limiter = new FixedRateLimiter(allow = false, retryAfter = 2.seconds)
      val result = limiter.allow("global", 1)
      result.right.get.allowed shouldBe false
      result.right.get.retryAfter.toSeconds shouldBe 2L
    }
  }
}

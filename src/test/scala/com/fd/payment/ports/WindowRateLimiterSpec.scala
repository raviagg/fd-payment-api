// Unit test file.
package com.fd.payment.impl.ports

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

import scala.concurrent.duration._

/** Unit tests for WindowRateLimiter behavior. */
final class WindowRateLimiterSpec extends AnyWordSpec with Matchers {
  "WindowRateLimiter" should {
    "allow when under the per-second limit" in {
      // Verify allow succeeds when within RPS limit.
      val limiter = new WindowRateLimiter(maxRps = 1)
      val result = limiter.allow("global", 1)
      result.isRight shouldBe true
      result.right.get.allowed shouldBe true
    }

    "deny when limit is zero" in {
      // Verify deny behavior when limit is zero.
      val limiter = new WindowRateLimiter(maxRps = 0)
      val result = limiter.allow("global", 1)
      result.isRight shouldBe true
      result.right.get.allowed shouldBe false
      result.right.get.retryAfter should be > 0.millis
    }

    "reset the window on a new second" in {
      // Verify limiter resets window after the second changes.
      val limiter = new WindowRateLimiter(maxRps = 1)
      limiter.allow("global", 1)
      Thread.sleep(1100)
      val result = limiter.allow("global", 1)
      result.isRight shouldBe true
      result.right.get.allowed shouldBe true
    }
  }
}

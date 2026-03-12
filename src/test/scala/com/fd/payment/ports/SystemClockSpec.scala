// Unit test file.
package com.fd.payment.impl.ports

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

import java.time.Instant

/** Unit tests for SystemClock. */
final class SystemClockSpec extends AnyWordSpec with Matchers {
  "SystemClock" should {
    "return a recent UTC instant" in {
      // Verify clock returns a timestamp close to now.
      val clock = new SystemClock
      val now = Instant.now()
      val value = clock.nowUTC()
      value.isAfter(now.minusSeconds(5)) shouldBe true
      value.isBefore(now.plusSeconds(5)) shouldBe true
    }
  }
}

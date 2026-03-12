// Unit test file.
package com.fd.payment.impl.ports

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

/** Unit tests for UUIDTraceProvider. */
final class UUIDTraceProviderSpec extends AnyWordSpec with Matchers {
  "UUIDTraceProvider" should {
    "generate a traceId with prefix and fixed length" in {
      // Verify traceId format and length.
      val provider = new UUIDTraceProvider
      val traceId = provider.traceId()
      traceId.startsWith("trc_") shouldBe true
      traceId.length shouldBe 32
    }
  }
}

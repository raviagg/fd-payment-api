// Unit test file.
package com.fd.payment.impl.ports

import org.apache.kafka.clients.producer.{MockProducer, ProducerRecord}
import org.apache.kafka.common.serialization.StringSerializer
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

/** Unit tests for KafkaProducerClientImpl with MockProducer. */
final class KafkaProducerClientImplSpec extends AnyWordSpec with Matchers {
  "KafkaProducerClientImpl" should {
    "send records via underlying producer" in {
      // Verify send forwards the record to the underlying producer.
      val mock = new MockProducer[String, String](true, new StringSerializer, new StringSerializer)
      val client = new KafkaProducerClientImpl(mock)
      val record = new ProducerRecord[String, String]("topic-x", "k", "v")
      client.send(record)
      mock.history().size() shouldBe 1
      mock.history().get(0).topic() shouldBe "topic-x"
    }

    "construct with bootstrap servers" in {
      // Verify bootstrap constructor can be instantiated.
      val client = new KafkaProducerClientImpl("localhost:9092")
      client should not be null
    }
  }
}

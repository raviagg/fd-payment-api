package com.fd.payment.e2e.steps;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Assumptions;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.Properties;
import java.util.UUID;

/**
 * Step definitions for payment API E2E scenarios.
 */
public final class PaymentApiSteps {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final HttpClient httpClient = HttpClient.newHttpClient();

  private String apiBaseUrl;
  private String kafkaBootstrapServers;
  private String kafkaTopic;
  private Integer rateLimitBurst;

  private String eventId;
  private String payload;
  private String rawPayload;
  private int lastStatus;
  private String lastResponseBody;
  private int lastBurst429Count;

  /**
   * Verify required environment variables are available for E2E execution.
   */
  @Given("the e2e environment is configured")
  public void environmentConfigured() {
    apiBaseUrl = getenvRequired("API_BASE_URL");
    kafkaBootstrapServers = getenvRequired("KAFKA_BOOTSTRAP_SERVERS");
    kafkaTopic = getenvRequired("KAFKA_TOPIC");
    String burst = System.getenv("E2E_RATE_LIMIT_BURST");
    rateLimitBurst = burst == null || burst.isBlank() ? null : Integer.parseInt(burst);
  }

  /**
   * Build a valid payment event payload for successful acceptance.
   */
  @And("a valid payment event payload")
  public void validPaymentPayload() {
    eventId = newEventId();
    payload = buildPayload(eventId);
  }

  /**
   * Build a malformed JSON payload for invalid JSON testing.
   */
  @And("an invalid JSON payload")
  public void invalidJsonPayload() {
    rawPayload = "{\"eventId\":";
  }

  /**
   * Build a structurally valid payload that fails validation.
   */
  @And("a payment event payload with a missing event id")
  public void invalidPaymentPayload() {
    eventId = "";
    payload = buildPayload(eventId);
  }

  /**
   * Ensure a rate-limit burst configuration is present; otherwise skip scenario.
   */
  @And("a configured rate limit burst")
  public void configuredRateLimitBurst() {
    Assumptions.assumeTrue(rateLimitBurst != null && rateLimitBurst > 0,
      "E2E_RATE_LIMIT_BURST not configured; skipping rate limit scenario");
  }

  /**
   * Post the current JSON payload to the API endpoint.
   */
  @When("the client posts the payment event")
  public void postPaymentEvent() throws IOException, InterruptedException {
    HttpResponse<String> response = postJson(payload);
    lastStatus = response.statusCode();
    lastResponseBody = response.body();
  }

  /**
   * Post the current raw payload to the API endpoint.
   */
  @When("the client posts the raw payload")
  public void postRawPayload() throws IOException, InterruptedException {
    HttpResponse<String> response = postRaw(rawPayload);
    lastStatus = response.statusCode();
    lastResponseBody = response.body();
  }

  /**
   * Post a burst of events to validate rate limiting behavior.
   */
  @When("the client posts a burst of payment events")
  public void postBurst() throws IOException, InterruptedException {
    int burst = rateLimitBurst == null ? 0 : rateLimitBurst;
    int count429 = 0;
    for (int i = 0; i < burst; i += 1) {
      String id = newEventId();
      String body = buildPayload(id);
      HttpResponse<String> response = postJson(body);
      if (response.statusCode() == 429) {
        count429 += 1;
      }
    }
    lastBurst429Count = count429;
  }

  /**
   * Validate the HTTP status code matches the expected value.
   */
  @Then("the HTTP response status should be {int}")
  public void responseStatusShouldBe(int expected) {
    if (lastStatus != expected) {
      throw new AssertionError("Expected status " + expected + " but got " + lastStatus + ". Body: " + lastResponseBody);
    }
  }

  /**
   * Validate the response body includes the event id used in the request.
   */
  @Then("the response body should contain the event id")
  public void responseBodyContainsEventId() throws IOException {
    JsonNode node = MAPPER.readTree(lastResponseBody);
    String bodyEventId = node.get("eventId").asText();
    if (!eventId.equals(bodyEventId)) {
      throw new AssertionError("Expected eventId " + eventId + " but got " + bodyEventId);
    }
  }

  /**
   * Validate a Kafka record appears on the configured topic for the event id.
   */
  @Then("the event should appear on the Kafka topic")
  public void eventShouldAppearOnKafka() {
    Properties props = new Properties();
    props.put("bootstrap.servers", kafkaBootstrapServers);
    props.put("group.id", "fd-payment-e2e-" + UUID.randomUUID());
    props.put("auto.offset.reset", "latest");
    props.put("key.deserializer", StringDeserializer.class.getName());
    props.put("value.deserializer", StringDeserializer.class.getName());

    boolean found = false;
    try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
      consumer.subscribe(Collections.singletonList(kafkaTopic));
      long deadline = System.currentTimeMillis() + 15000;
      while (System.currentTimeMillis() < deadline && !found) {
        ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(1000));
        for (ConsumerRecord<String, String> record : records) {
          if (record.value() != null && record.value().contains(eventId)) {
            found = true;
            break;
          }
        }
      }
    }

    if (!found) {
      throw new AssertionError("EventId " + eventId + " not found on Kafka topic " + kafkaTopic);
    }
  }

  /**
   * Validate that at least one 429 response was seen during burst testing.
   */
  @Then("at least one response should be 429")
  public void atLeastOne429() {
    if (lastBurst429Count < 1) {
      throw new AssertionError("Expected at least one 429 response, got " + lastBurst429Count);
    }
  }

  private HttpResponse<String> postJson(String body) throws IOException, InterruptedException {
    HttpRequest request = HttpRequest.newBuilder()
      .uri(URI.create(apiBaseUrl + "/v1/payments/events"))
      .header("Content-Type", "application/json")
      .POST(HttpRequest.BodyPublishers.ofString(body))
      .build();
    return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
  }

  private HttpResponse<String> postRaw(String body) throws IOException, InterruptedException {
    HttpRequest request = HttpRequest.newBuilder()
      .uri(URI.create(apiBaseUrl + "/v1/payments/events"))
      .header("Content-Type", "application/json")
      .POST(HttpRequest.BodyPublishers.ofString(body))
      .build();
    return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
  }

  private static String newEventId() {
    return "evt_" + System.currentTimeMillis() + "_" + UUID.randomUUID();
  }

  private static String buildPayload(String id) {
    return "{" +
      "\"eventId\":\"" + id + "\"," +
      "\"eventType\":\"PAYMENT_AUTHORIZED\"," +
      "\"occurredAt\":\"2026-03-10T10:15:00Z\"," +
      "\"merchant\":{\"merchantId\":\"m_e2e\",\"name\":\"E2E Merchant\",\"categoryCode\":\"5732\",\"country\":\"US\"}," +
      "\"payment\":{\"paymentId\":\"p_e2e\",\"orderId\":\"o_e2e\",\"amount\":{\"value\":1299,\"currency\":\"USD\"},\"method\":{\"type\":\"CARD\",\"cardBin\":\"411111\",\"cardLast4\":\"4242\"}}," +
      "\"customer\":{\"customerId\":\"c_e2e\",\"emailHash\":\"hash\",\"ipAddress\":\"198.51.100.10\",\"deviceId\":\"dev_e2e\"}," +
      "\"metadata\":{\"channel\":\"WEB\",\"sourceSystem\":\"e2e-tests\"}" +
      "}";
  }

  private static String getenvRequired(String name) {
    String value = System.getenv(name);
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Missing required environment variable: " + name);
    }
    return value;
  }
}

Feature: Payment API end-to-end behavior
  This feature validates HTTP responses and Kafka publication on real infrastructure.

  # E2E: send a valid event and validate the HTTP response and Kafka publication.
  Scenario: Accept valid payment event and publish to Kafka
    Given the e2e environment is configured
    And a valid payment event payload
    When the client posts the payment event
    Then the HTTP response status should be 202
    And the response body should contain the event id
    And the event should appear on the Kafka topic

  # E2E: send malformed JSON and verify the API rejects it with 400.
  Scenario: Reject malformed JSON payload
    Given the e2e environment is configured
    And an invalid JSON payload
    When the client posts the raw payload
    Then the HTTP response status should be 400

  # E2E: send a payload that fails validation and verify 422.
  Scenario: Reject payload that fails validation
    Given the e2e environment is configured
    And a payment event payload with a missing event id
    When the client posts the payment event
    Then the HTTP response status should be 422

  # E2E: optionally validate rate limiting if burst settings are provided.
  Scenario: Enforce throughput rate limiting
    Given the e2e environment is configured
    And a configured rate limit burst
    When the client posts a burst of payment events
    Then at least one response should be 429

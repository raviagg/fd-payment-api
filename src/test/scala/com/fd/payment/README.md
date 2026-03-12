# Unit Test Plan (Scaffold)

These tests are implemented and can be executed once dependencies and runtime configs are available.

## Service behavior

- Validation failures -> 422 mapping
- Rate limit exceeded -> 429 mapping with retryAfter
- Kafka publish failure -> 503 mapping
- Successful publish -> 202 with topic and partition key
- Partition key == merchantId
- Required Kafka headers included
- Publisher is not called when rate limited
- Trace ID is consistent across response and headers

## Validator behavior

- Required fields checks
- Currency and amount validation

## Rate limiter behavior

- Allow under threshold
- Deny with retryAfter over threshold

## Publisher behavior

- Uses partition key
- Propagates failures

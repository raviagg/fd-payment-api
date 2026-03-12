# End-to-End Tests

E2E tests execute against deployed infrastructure (not local mocks).

## Scope

- Send HTTP event to deployed API
- Validate event is present on target Kafka topic
- Validate expected HTTP behavior under configured rate limits

## Cucumber E2E Suite (Primary)

Location: `tests/e2e/cucumber`

Run:

```bash
cd tests/e2e/cucumber
mvn -q test
```

### Required Environment Variables
- `API_BASE_URL` (example: `https://payments.example.com`)
- `KAFKA_BOOTSTRAP_SERVERS` (example: `kafka.prod:9092`)
- `KAFKA_TOPIC` (example: `fraud.payment.events.v1`)

### Optional Environment Variables
- `E2E_RATE_LIMIT_BURST` number of rapid requests to send for rate-limit validation

## Jenkins Integration

The Jenkins pipeline runs Cucumber E2E tests when `RUN_E2E=true` is provided as a build parameter.
## Runner

Use the script below to execute the E2E suite:

```bash
./tests/e2e/run.sh
```

### Required Environment Variables
- `API_BASE_URL` (example: `https://payments.example.com`)
- `KAFKA_BOOTSTRAP_SERVERS` (example: `kafka.prod:9092`)
- `KAFKA_TOPIC` (example: `fraud.payment.events.v1`)

### Optional Environment Variables
- `KAFKA_CONSUMER_BIN` path to `kafka-console-consumer` if it is not on `PATH`
- `E2E_RATE_LIMIT_BURST` number of rapid requests to send for rate-limit validation
- `E2E_EXPECT_429` set to `false` to avoid failing when 429 is not expected

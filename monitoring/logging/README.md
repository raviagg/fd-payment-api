# Logging

## Convention

- Structured JSON logs
- Include `traceId`, `eventId`, `eventType`, `status`, and `latencyMs`
- Never log sensitive payment/cardholder data

## Levels

- `INFO` for accepted requests and publish success
- `WARN` for validation failures and rate limiting
- `ERROR` for publish failures and internal errors

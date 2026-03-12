# Payment API Design (V1)

This document defines the first version of:
- HTTP API contract
- Kafka message format
- Service architecture and communication flow

## 1) HTTP API Contract

### Endpoint
- Method: `POST`
- Path: `/v1/payments/events`
- Content-Type: `application/json`

### Purpose
Accept a payment event from an upstream producer and publish a normalized event to Kafka for downstream fraud detection services.

### Request Body

```json
{
  "eventId": "evt_9f58a4d8-1d29-4d47-bcb2-ec6e11223344",
  "eventType": "PAYMENT_AUTHORIZED",
  "occurredAt": "2026-03-09T20:15:31.123Z",
  "merchant": {
    "merchantId": "m_100045",
    "name": "Acme Electronics",
    "categoryCode": "5732",
    "country": "US"
  },
  "payment": {
    "paymentId": "p_200078",
    "orderId": "o_300991",
    "amount": {
      "value": 12999,
      "currency": "USD"
    },
    "method": {
      "type": "CARD",
      "cardBin": "411111",
      "cardLast4": "4242"
    }
  },
  "customer": {
    "customerId": "c_55001",
    "emailHash": "f4a2b8d03ab1d6f9340b2f40f6c6f8a7c3d2e1f0a9b8c7d6e5f4a3b2c1d0e9f8",
    "ipAddress": "198.51.100.10",
    "deviceId": "dev_889900"
  },
  "metadata": {
    "channel": "WEB",
    "sourceSystem": "checkout-service"
  }
}
```

### Request Validation Rules (V1)
- `eventId`: required, string, UUID-like or unique string, max 100 chars.
- `eventType`: required, enum:
  - `PAYMENT_AUTHORIZED`
  - `PAYMENT_CAPTURED`
  - `PAYMENT_FAILED`
  - `PAYMENT_REFUNDED`
- `occurredAt`: required, RFC3339 timestamp in UTC.
- `merchant.merchantId`: required, non-empty string.
- `payment.paymentId`: required, non-empty string.
- `payment.amount.value`: required, integer, minimum `1` (minor units like cents).
- `payment.amount.currency`: required, ISO-4217 uppercase (e.g., `USD`).
- `metadata.sourceSystem`: required, non-empty string.

### Success Response

#### `202 Accepted`

Used when request is valid and event is accepted for publication.

```json
{
  "status": "ACCEPTED",
  "eventId": "evt_9f58a4d8-1d29-4d47-bcb2-ec6e11223344",
  "topic": "fraud.payment.events.v1",
  "partitionKey": "m_100045",
  "receivedAt": "2026-03-09T20:15:31.223Z",
  "traceId": "trc_01HQW6H3TQG2P6M6ZV84Y1E4JA"
}
```

### Failure Responses

#### `400 Bad Request` (malformed JSON)

```json
{
  "status": "REJECTED",
  "error": {
    "code": "INVALID_JSON",
    "message": "Request body is not valid JSON"
  },
  "traceId": "trc_01HQW6H3TQG2P6M6ZV84Y1E4JA"
}
```

#### `422 Unprocessable Entity` (validation failure)

```json
{
  "status": "REJECTED",
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "One or more fields failed validation",
    "details": [
      {
        "field": "payment.amount.currency",
        "issue": "must be ISO-4217 uppercase code"
      }
    ]
  },
  "traceId": "trc_01HQW6H3TQG2P6M6ZV84Y1E4JA"
}
```

#### `503 Service Unavailable` (Kafka unavailable/publish timeout)

```json
{
  "status": "RETRYABLE_FAILURE",
  "error": {
    "code": "PUBLISH_FAILED",
    "message": "Unable to publish event at this time"
  },
  "traceId": "trc_01HQW6H3TQG2P6M6ZV84Y1E4JA"
}
```

#### `429 Too Many Requests` (throughput limit exceeded)

```json
{
  "status": "RETRYABLE_FAILURE",
  "error": {
    "code": "RATE_LIMITED",
    "message": "Configured throughput exceeded"
  },
  "traceId": "trc_01HQW6H3TQG2P6M6ZV84Y1E4JA"
}
```

## 2) Kafka Message Format

### Topic
- `fraud.payment.events.v1`

### Partition Key
- Recommended: `merchant.merchantId`
- Reason: keeps merchant event ordering stable for downstream detection models.

### Kafka Headers (recommended)
- `event_id`: request `eventId`
- `event_type`: request `eventType`
- `trace_id`: generated/forwarded correlation id
- `schema_version`: `1`
- `produced_at`: UTC timestamp

### Message Value (JSON, V1)

```json
{
  "schemaVersion": 1,
  "eventId": "evt_9f58a4d8-1d29-4d47-bcb2-ec6e11223344",
  "eventType": "PAYMENT_AUTHORIZED",
  "occurredAt": "2026-03-09T20:15:31.123Z",
  "ingestedAt": "2026-03-09T20:15:31.223Z",
  "traceId": "trc_01HQW6H3TQG2P6M6ZV84Y1E4JA",
  "merchant": {
    "merchantId": "m_100045",
    "name": "Acme Electronics",
    "categoryCode": "5732",
    "country": "US"
  },
  "payment": {
    "paymentId": "p_200078",
    "orderId": "o_300991",
    "amountMinor": 12999,
    "currency": "USD",
    "methodType": "CARD",
    "cardBin": "411111",
    "cardLast4": "4242"
  },
  "customer": {
    "customerId": "c_55001",
    "emailHash": "f4a2b8d03ab1d6f9340b2f40f6c6f8a7c3d2e1f0a9b8c7d6e5f4a3b2c1d0e9f8",
    "ipAddress": "198.51.100.10",
    "deviceId": "dev_889900"
  },
  "metadata": {
    "channel": "WEB",
    "sourceSystem": "checkout-service"
  }
}
```

### Compatibility Rules
- Additive changes only within V1 (new optional fields).
- Breaking changes require new topic and/or `schemaVersion` bump.
- Consumers should ignore unknown fields.
- Event serialization format is JSON only (no Avro/Protobuf in V1).

## 3) Architecture (Components + Communication)

### Components
1. API Client (checkout/payment upstream)
2. Payment API Service
3. Request Validator
4. Rate Limiter (throughput-config driven)
5. Kafka Producer Module
6. Kafka Cluster (`fraud.payment.events.v1`)
7. Fraud Detection Consumers (downstream, out of scope for this service)
8. Observability Stack (logs, metrics, tracing)
9. Kubernetes HPA (CPU-based pod autoscaling)

### Request-to-Event Flow
1. Client sends `POST /v1/payments/events`.
2. Service validates payload and required business constraints.
3. Service checks current throughput against configured rate limit.
4. If throughput is exceeded, service returns `429 Too Many Requests`.
5. Service maps request to canonical Kafka event shape.
6. Producer publishes to Kafka topic with merchant-based partition key.
7. Service returns `202 Accepted` after broker ack.
8. Downstream fraud systems consume and process asynchronously.

### Logical Diagram

```mermaid
flowchart LR
  A["Upstream Payment Producer"] -->|HTTP POST /v1/payments/events| B["Payment API Service"]
  B --> C["Validation Layer"]
  C --> D["Rate Limiter"]
  D -->|under limit| E["Kafka Producer"]
  D -->|over limit| I["429 Response"]
  E -->|publish event| F["Kafka Topic: fraud.payment.events.v1"]
  F --> G["Fraud Detection Services"]
  B --> H["Logs / Metrics / Traces"]
  J["Kubernetes HPA (CPU)"] --> B
```

### Non-Functional Baseline (V1)
- Availability target: `99.9%`
- End-to-end publish latency target (p95): `< 150ms` (excluding client network)
- At-least-once delivery semantics from API to Kafka
- Correlation support via `traceId` in response, logs, and Kafka headers
- Deployment model: multi-pod service with horizontal scaling.
- Autoscaling signal: CPU-based HPA.
- Throughput governance:
  - Service throughput limit is configurable (requests/sec).
  - Pods may scale out on CPU only until configured max throughput is reached.
  - Once max throughput is reached, additional requests must receive `429`.

## Explicit Scope Decisions (Locked for V1)
- No dedup/idempotency logic in this API; any dedup handling is downstream.
- JSON is the only payload format for API and Kafka message values.

## 4) Testing Strategy (Unit vs Testcontainers)

### Unit Tests
Use unit tests for deterministic logic that does not require real infrastructure:
- Validation rules, rate limiting decisions, and error mapping.
- JSON encoding/decoding and config parsing.
- Service/handler behavior using stubs or mocks.
- Metrics/logging invocation semantics.

### Testcontainers Integration Tests
Use Testcontainers when you need real broker behavior or client library semantics:
- Kafka publish/consume correctness with real headers and partition keys.
- Producer/client behavior that mocks do not faithfully reproduce (timeouts, retries, metadata).
- Cross-component contract verification where infrastructure details matter.

### Rule of Thumb
Default to unit tests for speed and determinism. Add a Testcontainers integration test only when the behavior cannot be trusted without a real dependency.
- No API auth in V1 (no API keys, mTLS, or OAuth2 for now).
- Configurable rate limiting is required in V1.

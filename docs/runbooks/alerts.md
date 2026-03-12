# Alert Runbook (Scaffold)

This runbook references log keywords emitted by the service and the Prometheus metrics used for alerting.

## Common Log Keywords

- `http.request.start`
- `http.request.success`
- `http.request.failure`
- `payment_event.accept.start`
- `payment_event.accept.validation_failed`
- `payment_event.accept.rate_limited`
- `payment_event.accept.success`
- `payment_event.publish.failed`
- `kafka.publish.success`
- `kafka.publish.failure`

## Sample Log Messages (End-to-End Trace)

All log lines below share the same `traceId` to show the request lifecycle:

```
INFO  http.request.start endpoint=/v1/payments/events eventId=evt_123 eventType=PAYMENT_AUTHORIZED traceId=trc_1
INFO  payment_event.accept.start traceId=trc_1 eventId=evt_123 eventType=PAYMENT_AUTHORIZED
INFO  kafka.publish.success topic=fraud.payment.events.v1 key=m_100045 durationMs=12 traceId=trc_1
INFO  payment_event.accept.success traceId=trc_1 eventId=evt_123 durationMs=15
INFO  http.request.success endpoint=/v1/payments/events status=202 durationMs=16 traceId=trc_1
```

Failure examples (each with a single `traceId` per request):

```
WARN  payment_event.accept.validation_failed traceId=trc_2 error=payment.amount.currency must be ISO-4217
WARN  http.request.failure endpoint=/v1/payments/events status=422 durationMs=4 traceId=trc_2 code=VALIDATION_ERROR

WARN  payment_event.accept.rate_limited traceId=trc_3 retryAfterMs=2000
WARN  http.request.failure endpoint=/v1/payments/events status=429 durationMs=2 traceId=trc_3 code=RATE_LIMITED

ERROR kafka.publish.failure topic=fraud.payment.events.v1 key=m_100045 durationMs=150 traceId=trc_4 error=TimeoutException
ERROR payment_event.publish.failed traceId=trc_4 eventId=evt_999 error=TimeoutException durationMs=150
WARN  http.request.failure endpoint=/v1/payments/events status=503 durationMs=152 traceId=trc_4 code=PUBLISH_FAILED
```

## P0: Kafka publish failures

**Symptoms**
- Alert `PaymentApiKafkaPublishFailures` firing
- Elevated `fd_payment_api_publish_duration_ms{result="failure"}`

**Logs to search**
- `kafka.publish.failure` (topic/key, durationMs, error)
- `payment_event.publish.failed` (traceId, eventId, durationMs, error)

**Checks**
1. Check Kafka broker health and connectivity from pods.
2. Review producer config and DNS/network policy issues.
3. Check for spikes in publish latency or timeouts.

## P1: Elevated 5xx

**Symptoms**
- Alert `PaymentApiHigh5xxRate` firing
- Elevated `fd_payment_api_http_requests_total{status="503"}`

**Logs to search**
- `http.request.failure` with `status=503`
- `payment_event.publish.failed`

**Checks**
1. Verify Kafka health and topic availability.
2. Check for publish timeouts or network issues.
3. Review recent deploys for regressions.

## P1: Elevated 429

**Symptoms**
- Alert `PaymentApiHigh429Rate` firing
- Elevated `fd_payment_api_http_requests_total{status="429"}`

**Logs to search**
- `payment_event.accept.rate_limited` (traceId, retryAfterMs)
- `http.request.failure` with `status=429`

**Checks**
1. Confirm if traffic exceeded configured `MAX_THROUGHPUT_RPS`.
2. Verify CPU usage and HPA scaling behavior.
3. Consider tuning rate limits if load patterns changed.

## P2: Elevated 422 validation errors

**Symptoms**
- Increase in `fd_payment_api_validation_failures_total`
- Elevated `fd_payment_api_http_requests_total{status="422"}`

**Logs to search**
- `payment_event.accept.validation_failed` (error message)
- `http.request.failure` with `status=422`

**Checks**
1. Validate upstream producers and schema compliance.
2. Check recent changes in request contract.
3. Inspect specific field errors if logged upstream.

## P2: Increased latency

**Symptoms**
- Increase in `fd_payment_api_http_request_duration_ms`
- Increase in `fd_payment_api_publish_duration_ms{result="success"}`

**Logs to search**
- `http.request.success` (durationMs)
- `kafka.publish.success` (durationMs)

**Checks**
1. Check Kafka broker latency and cluster load.
2. Review CPU/memory pressure on pods.
3. Inspect network latency between API and Kafka.

# K6 Performance Tests

Store k6 scripts and scenarios here.

## Scripts

- `payment_api_perf.js` - high scale ramping arrival-rate test against `/v1/payments/events`.

## Run

```bash
k6 run tests/performance/k6/payment_api_perf.js
```

### Required Environment Variables
- `API_BASE_URL` (example: `https://payments.example.com`)

### Optional Environment Variables
- `K6_P95_MS` (default: `200`) - p95 latency threshold in milliseconds.
- `K6_ERROR_RATE` (default: `0.01`) - allowed error rate (fraction).

import http from 'k6/http';
import { check, sleep } from 'k6';
const baseUrl = __ENV.API_BASE_URL;
const p95Target = __ENV.K6_P95_MS || '200';
const errorRateTarget = __ENV.K6_ERROR_RATE || '0.01';

if (!baseUrl) {
  throw new Error('API_BASE_URL is required');
}

// Performance test configuration: ramping arrival rate to high throughput.
export const options = {
  scenarios: {
    // Test: sustain high request rate and measure latency under load.
    high_scale_ramp: {
      executor: 'ramping-arrival-rate',
      startRate: 50,
      timeUnit: '1s',
      preAllocatedVUs: 100,
      maxVUs: 1000,
      stages: [
        { target: 200, duration: '1m' },
        { target: 500, duration: '2m' },
        { target: 1000, duration: '2m' },
        { target: 0, duration: '30s' }
      ]
    }
  },
  thresholds: {
    // Enforce latency SLOs and error rate budgets.
    http_req_failed: [`rate<${errorRateTarget}`],
    http_req_duration: [`p(95)<${p95Target}`],
    'http_req_duration{expected_status:202}': [`p(95)<${p95Target}`]
  }
};

function buildPayload(eventId) {
  return JSON.stringify({
    eventId,
    eventType: 'PAYMENT_AUTHORIZED',
    occurredAt: '2026-03-10T10:15:00Z',
    merchant: {
      merchantId: 'm_perf',
      name: 'Perf Merchant',
      categoryCode: '5732',
      country: 'US'
    },
    payment: {
      paymentId: `p_${eventId}`,
      orderId: `o_${eventId}`,
      amount: { value: 1299, currency: 'USD' },
      method: { type: 'CARD', cardBin: '411111', cardLast4: '4242' }
    },
    customer: {
      customerId: 'c_perf',
      emailHash: 'hash',
      ipAddress: '198.51.100.10',
      deviceId: 'dev_perf'
    },
    metadata: { channel: 'WEB', sourceSystem: 'k6' }
  });
}

function newEventId() {
  return `evt_${Date.now()}_${__VU}_${__ITER}`;
}

export default function () {
  const eventId = newEventId();
  const payload = buildPayload(eventId);

  const res = http.post(`${baseUrl}/v1/payments/events`, payload, {
    headers: { 'Content-Type': 'application/json' },
    tags: { expected_status: '202' }
  });

  // Test: validate the API returns 202 for valid payloads.
  check(res, {
    'status is 202': (r) => r.status === 202
  });

  sleep(0.1);
}

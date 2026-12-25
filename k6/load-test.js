// Quarter-end reporting crunch: 200 requests/second for 60 s against the busiest read endpoint
// (stock price history, which dashboards poll). Pass criteria: p95 < 300 ms, <1% failures.
//
//   RATE_LIMIT_RPM=1000000 docker compose up --build -d     # lift the per-IP limit for the test
//   k6 run k6/load-test.js                                  # or: k6 run -e BASE_URL=http://host:8080 k6/load-test.js
import http from 'k6/http';
import { check } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8080';

export const options = {
  scenarios: {
    quarter_end_crunch: {
      executor: 'constant-arrival-rate',
      rate: 200,
      timeUnit: '1s',
      duration: '60s',
      preAllocatedVUs: 100,
      maxVUs: 400,
    },
  },
  thresholds: {
    http_req_duration: ['p(95)<300', 'p(99)<600'],
    http_req_failed: ['rate<0.01'],
    checks: ['rate>0.99'],
  },
};

function iso(d) { return d.toISOString().slice(0, 10); }

export function setup() {
  const login = http.post(`${BASE}/api/auth/login`, JSON.stringify({ username: 'user', password: 'User@123' }),
    { headers: { 'Content-Type': 'application/json' } });
  const token = login.json('token');
  const auth = { headers: { Authorization: `Bearer ${token}` } };
  const stocks = http.get(`${BASE}/api/stocks?size=10`, auth).json('content');
  const to = new Date();
  const from = new Date(Date.now() - 365 * 24 * 3600 * 1000);
  return { auth, ids: stocks.map((s) => s.id), from: iso(from), to: iso(to) };
}

export default function (data) {
  const id = data.ids[Math.floor(Math.random() * data.ids.length)];
  const adjusted = Math.random() < 0.5;
  const res = http.get(`${BASE}/api/stocks/${id}/prices?from=${data.from}&to=${data.to}&adjusted=${adjusted}`, data.auth);
  check(res, { 'status is 200': (r) => r.status === 200 });
}

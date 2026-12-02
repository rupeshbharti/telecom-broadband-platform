import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [
    { duration: '30s', target: 50 },
    { duration: '1m', target: 150 },
    { duration: '3m', target: 300 },
    { duration: '30s', target: 0 },
  ],
  thresholds: {
    http_req_duration: ['p(95)<300'],
    http_req_failed: ['rate<0.01'],
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080/api/v1';

export function setup() {
  const res = http.post(
    `${BASE_URL}/auth/login`,
    JSON.stringify({ username: 'user', password: 'user123' }),
    { headers: { 'Content-Type': 'application/json' } }
  );
  check(res, { 'logged in': (r) => r.status === 200 });
  return { token: res.json('accessToken') };
}

export default function (data) {
  const headers = {
    Authorization: `Bearer ${data.token}`,
    'Content-Type': 'application/json',
  };

  // 90% catalog/compare reads, 10% recharge writes
  if (Math.random() < 0.9) {
    const listRes = http.get(`${BASE_URL}/plans?circle=UPE&sort=price,asc`, { headers });
    check(listRes, { 'plans status 200': (r) => r.status === 200 });

    const compareRes = http.get(`${BASE_URL}/plans/compare?ids=1,2,3&circle=UPE`, { headers });
    check(compareRes, { 'compare status 200': (r) => r.status === 200 });
  } else {
    const idempKey = `k6-${__VU}-${__ITER}-${Date.now()}`;
    const rechargeRes = http.post(
      `${BASE_URL}/recharges`,
      JSON.stringify({ subscriberId: 1, planId: 2, circleCode: 'UPE', simulateFailure: false }),
      { headers: { ...headers, 'Idempotency-Key': idempKey } }
    );
    check(rechargeRes, { 'recharge 201': (r) => r.status === 201 });
  }

  sleep(0.5);
}

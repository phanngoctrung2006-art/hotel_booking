import http from 'k6/http';
import { check, fail } from 'k6';
import { Counter, Rate, Trend } from 'k6/metrics';
import { b64decode } from 'k6/encoding';
import { randomBytes } from 'k6/crypto';

const origin = __ENV.BASE_URL || 'https://cl72c30e22.execute-api.us-east-1.amazonaws.com';
if (!/^https:\/\/[a-z0-9]+\.execute-api\.us-east-1\.amazonaws\.com$/.test(origin)) {
  throw new Error('BASE_URL must be the approved AWS HTTPS origin, without a trailing slash.');
}
const vus = Number(__ENV.VUS || 1);
const orders = Number(__ENV.ORDERS || 1);
const hotelId = Number(__ENV.HOTEL_ID || 9101);
const roomTypeId = Number(__ENV.ROOM_TYPE_ID || 9111);
const city = encodeURIComponent(__ENV.CITY || 'Đà Nẵng');
const checkIn = __ENV.CHECK_IN;
const checkOut = __ENV.CHECK_OUT;
if (!__ENV.TEST_EMAIL || !__ENV.TEST_PASSWORD || !/^\d{4}-\d{2}-\d{2}$/.test(checkIn || '') ||
    !/^\d{4}-\d{2}-\d{2}$/.test(checkOut || '') || checkIn >= checkOut || Date.parse(checkIn) <= Date.now()) {
  throw new Error('Set TEST_EMAIL, TEST_PASSWORD, and future CHECK_IN/CHECK_OUT dates.');
}
if (![vus, orders, hotelId, roomTypeId].every(n => Number.isSafeInteger(n) && n > 0) ||
    vus > 10 || orders < vus || orders > 50) {
  throw new Error('Use 1–10 VUs and VUS–50 total test orders, within available inventory.');
}

export const options = {
  scenarios: {
    booking: orders === vus
      ? { executor: 'per-vu-iterations', vus, iterations: 1, maxDuration: '5m' }
      : { executor: 'shared-iterations', vus, iterations: orders, maxDuration: '5m' },
  },
  maxRedirects: 0,
  summaryTrendStats: ['avg', 'med', 'max', 'p(95)'],
  thresholds: { booking_failed: ['rate==0'] },
};

const bookings = new Counter('booking_success');
const failures = new Rate('booking_failed');
const flowTime = new Trend('booking_flow_duration', true);
// A synthetic one-pixel PNG, supplied solely to exercise the upload endpoint.
const documentImage = b64decode('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=');
const jsonHeaders = { 'Content-Type': 'application/json' };

function requireResult(response, status, step) {
  if (!check(response, { [`${step} HTTP ${status}`]: r => r.status === status })) {
    fail(`${step} returned HTTP ${response.status}`);
  }
  return response.json();
}

export default function () {
  const start = Date.now();
  let completed = false;
  try {
    const session = requireResult(http.post(`${origin}/api/auth/login`, JSON.stringify({
      email: __ENV.TEST_EMAIL, password: __ENV.TEST_PASSWORD,
    }), { headers: jsonHeaders, tags: { name: 'login' } }), 200, 'login');
    if (!session.token) fail('Login response had no token');
    const auth = { Authorization: `Bearer ${session.token}` };
    const search = requireResult(http.get(
      `${origin}/api/rooms?city=${city}&hotelId=${hotelId}&checkIn=${checkIn}&checkOut=${checkOut}`,
      { tags: { name: 'search_rooms' } },
    ), 200, 'search');
    if (!search.items?.some(hotel => hotel.id === hotelId)) fail('Test hotel unavailable for those dates');

    const document = requireResult(http.post(`${origin}/api/bookings/documents`, {
      type: 'CCCD', file: http.file(documentImage, 'synthetic.png', 'image/png'),
    }, { headers: auth, tags: { name: 'upload_document' } }), 200, 'upload');
    if (!document.id) fail('Upload response had no document id');
    const key = Array.from(new Uint8Array(randomBytes(16)), x => x.toString(16).padStart(2, '0')).join('');
    const booking = requireResult(http.post(`${origin}/api/bookings`, JSON.stringify({
      hotelId, checkIn, checkOut,
      slots: [{ slotId: '1', roomTypeId, guests: [{ name: 'Khách tải thử', documentId: document.id }] }],
    }), { headers: { ...auth, ...jsonHeaders, 'Idempotency-Key': key }, tags: { name: 'create_booking' } }), 202, 'create');
    if (!booking.id) fail('Create response had no booking id');
    const detail = requireResult(http.get(`${origin}/api/bookings/${booking.id}`, {
      headers: auth, tags: { name: 'check_booking' },
    }), 200, 'detail');
    if (!check(detail, {
      'booking held and awaiting staff approval': b => b.id === booking.id &&
        b.status === 'Đang chờ nhân viên xác nhận' && b.allocation?.state === 'HELD',
    })) fail(`Booking ${booking.id} did not reach held state`);
    completed = true;
    bookings.add(1);
    console.log(`VU ${__VU}: test booking ${booking.id} is awaiting approval`);
  } finally {
    failures.add(!completed);
    if (completed) flowTime.add(Date.now() - start);
  }
}

// AC-11: with 50 simultaneous users, 95% of public API calls finish within 300 ms and under 1% fail.
import { check, sleep } from 'k6';
import http from 'k6/http';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export const options = {
  scenarios: {
    readers: {
      executor: 'ramping-vus',
      stages: [
        { duration: '10s', target: 50 },
        { duration: __ENV.HOLD || '40s', target: 50 },
        { duration: '5s', target: 0 },
      ],
    },
  },
  thresholds: {
    http_req_duration: ['p(95)<300'],
    http_req_failed: ['rate<0.01'],
    checks: ['rate>0.99'],
  },
};

export default function readTheBlog() {
  const list = get('/api/content/posts?size=5', 'list');
  get('/api/content/tags', 'tags');
  get('/api/content/posts?q=test', 'search');
  const posts = list.json('items');
  if (posts && posts.length > 0) {
    const { slug } = posts[Math.floor(Math.random() * posts.length)];
    get(`/api/content/posts/${slug}`, 'post');
    get(`/api/engagement/comments?postSlug=${slug}`, 'comments');
  }
  sleep(1);
}

function get(path, name) {
  const response = http.get(BASE_URL + path, { tags: { name } });
  check(response, { 'status is 200': (r) => r.status === 200 });
  return response;
}

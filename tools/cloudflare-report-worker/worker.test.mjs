import test from 'node:test';
import assert from 'node:assert/strict';
import { handleRequest } from './worker.mjs';

function createMockKv() {
  const store = new Map();
  return {
    async put(key, val) {
      store.set(key, val);
    },
    async get(key) {
      return store.get(key) ?? null;
    },
    async list({ prefix = '', limit = 100 } = {}) {
      const keys = Array.from(store.keys())
        .filter((k) => k.startsWith(prefix))
        .slice(0, limit)
        .map((name) => ({ name }));
      return { keys };
    },
  };
}

test('POST /api/reports stores valid report and GET /api/reports returns it with valid Bearer token', async () => {
  const env = {
    REPORTS_KV: createMockKv(),
    REPORT_SOURCE_TOKEN: 'secret-token-123',
    ALLOWED_ORIGIN: 'https://yourrefri.pages.dev',
  };

  const postReq = new Request('https://yourrefri.pages.dev/api/reports', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Origin: 'https://yourrefri.pages.dev' },
    body: JSON.stringify({
      category: 'bug',
      title: 'Không mở được chi tiết món',
      description: 'Bấm vào món canh chua không chuyển màn hình.',
      appVersion: '1.0.8',
      device: 'Pixel 7 · Android 15',
    }),
  });

  const postRes = await handleRequest(postReq, env);
  assert.equal(postRes.status, 201);
  const postJson = await postRes.json();
  assert.equal(postJson.ok, true);
  assert.ok(postJson.id);

  // Unauthorized GET must be rejected
  const unauthRes = await handleRequest(new Request('https://yourrefri.pages.dev/api/reports'), env);
  assert.equal(unauthRes.status, 401);

  // Authorized GET returns the stored report
  const authRes = await handleRequest(
    new Request('https://yourrefri.pages.dev/api/reports', {
      headers: { Authorization: 'Bearer secret-token-123' },
    }),
    env
  );
  assert.equal(authRes.status, 200);
  const feed = await authRes.json();
  assert.equal(feed.reports.length, 1);
  assert.equal(feed.reports[0].title, 'Không mở được chi tiết món');
  assert.equal(feed.reports[0].source, 'user-feedback');
});

test('POST /api/reports silently drops honeypot spam and rejects short payloads', async () => {
  const kv = createMockKv();
  const env = { REPORTS_KV: kv, REPORT_SOURCE_TOKEN: 'tok' };

  const spamRes = await handleRequest(
    new Request('https://yourrefri.pages.dev/api/reports', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ title: 'Buy now', description: 'Spam link', website: 'http://spam.example' }),
    }),
    env
  );
  assert.equal(spamRes.status, 202);
  assert.equal((await kv.list({ prefix: 'report:' })).keys.length, 0);

  const shortRes = await handleRequest(
    new Request('https://yourrefri.pages.dev/api/reports', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ title: 'a', description: 'b' }),
    }),
    env
  );
  assert.equal(shortRes.status, 400);
});

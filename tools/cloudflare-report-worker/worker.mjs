/**
 * Cloudflare Worker API for YourRefri User Reports.
 * - POST /api/reports : Accepts user feedback from https://yourrefri.pages.dev/report -> KV
 * - GET  /api/reports : Bearer-protected JSON feed for GitHub Report Worker (scripts/report-worker.mjs)
 */

const REPORT_TTL_SECONDS = 30 * 24 * 60 * 60; // 30 days

function corsHeaders(request, env) {
  const origin = request.headers.get('Origin') || '';
  const allowed = (env?.ALLOWED_ORIGIN || 'https://yourrefri.pages.dev').split(',').map((s) => s.trim());
  const allowOrigin =
    allowed.includes(origin) || /^http:\/\/localhost(:\d+)?$/.test(origin)
      ? origin
      : allowed[0];
  return {
    'Access-Control-Allow-Origin': allowOrigin,
    'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type, Authorization',
    'Vary': 'Origin',
  };
}

function jsonResponse(body, status, headers = {}) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json; charset=utf-8', ...headers },
  });
}

function constantTimeEqual(a, b) {
  const s1 = String(a || '');
  const s2 = String(b || '');
  if (s1.length === 0 || s1.length !== s2.length) return false;
  let diff = 0;
  for (let i = 0; i < s1.length; i += 1) {
    diff |= s1.charCodeAt(i) ^ s2.charCodeAt(i);
  }
  return diff === 0;
}

function cleanText(val, maxLen) {
  return String(val ?? '')
    .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, '')
    .trim()
    .slice(0, maxLen);
}

export async function handleRequest(request, env) {
  const url = new URL(request.url);
  const cors = corsHeaders(request, env);

  if (request.method === 'OPTIONS') {
    return new Response(null, { status: 204, headers: cors });
  }

  if (url.pathname !== '/api/reports') {
    return jsonResponse({ error: 'Not found' }, 404, cors);
  }

  if (!env?.REPORTS_KV) {
    return jsonResponse({ error: 'REPORTS_KV binding not configured' }, 500, cors);
  }

  if (request.method === 'POST') {
    let body;
    try {
      body = await request.json();
    } catch {
      return jsonResponse({ error: 'Invalid JSON payload' }, 400, cors);
    }

    // Silent honeypot drop for spam bots
    if (body && typeof body.website === 'string' && body.website.trim().length > 0) {
      return jsonResponse({ ok: true, accepted: true }, 202, cors);
    }

    const title = cleanText(body?.title, 140);
    const description = cleanText(body?.description, 1500);
    if (title.length < 3 || description.length < 3) {
      return jsonResponse({ error: 'Title and description must be at least 3 characters.' }, 400, cors);
    }

    const category = ['bug', 'recipe', 'idea'].includes(body?.category) ? body.category : 'bug';
    const report = {
      id: `${Date.now()}-${crypto.randomUUID().slice(0, 8)}`,
      source: 'user-feedback',
      category,
      severity: category === 'bug' ? 'medium' : 'low',
      title,
      description,
      appVersion: cleanText(body?.appVersion || 'web', 40),
      device: cleanText(body?.device || 'unknown', 80),
      reportedAt: new Date().toISOString(),
    };

    const key = `report:${report.id}`;
    await env.REPORTS_KV.put(key, JSON.stringify(report), { expirationTtl: REPORT_TTL_SECONDS });
    return jsonResponse({ ok: true, id: report.id }, 201, cors);
  }

  if (request.method === 'GET') {
    const auth = request.headers.get('Authorization') || '';
    const token = auth.startsWith('Bearer ') ? auth.slice(7).trim() : '';
    if (!env.REPORT_SOURCE_TOKEN || !constantTimeEqual(token, env.REPORT_SOURCE_TOKEN)) {
      return jsonResponse({ error: 'Unauthorized' }, 401, cors);
    }

    const limit = Math.min(100, Math.max(1, Number(url.searchParams.get('limit') || 50)));
    const listed = await env.REPORTS_KV.list({ prefix: 'report:', limit });
    const reports = [];
    for (const k of listed.keys || []) {
      const raw = await env.REPORTS_KV.get(k.name);
      if (!raw) continue;
      try {
        reports.push(JSON.parse(raw));
      } catch {
        // Skip malformed KV entry
      }
    }
    reports.sort((a, b) => String(b.reportedAt || '').localeCompare(String(a.reportedAt || '')));
    return jsonResponse({ reports }, 200, cors);
  }

  return jsonResponse({ error: 'Method not allowed' }, 405, cors);
}

export default {
  fetch: handleRequest,
};

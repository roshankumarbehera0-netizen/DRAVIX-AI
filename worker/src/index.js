// DRAVIX AI — free chat API backed by Cloudflare Workers AI
// POST /api/chat { messages: [{role, content}] } -> { reply: string }

const MODEL = "@cf/meta/llama-3.1-8b-instruct-fast";
const MAX_MESSAGES = 40;
const MAX_CHARS = 6000;
const DAILY_LIMIT = 80; // messages per IP per day (free demo tier)
const WINDOW = 24 * 60 * 60 * 1000;

const ALLOWED_ORIGINS = new Set([
  "https://dravix-ai.pages.dev",
  "https://www.dravix-ai.pages.dev",
  "http://localhost:8901",
  "http://localhost:8080",
  "http://127.0.0.1:8901",
]);

// best-effort per-IP rate limit (per isolate — not global, but a floor)
const hits = new Map();

function limited(ip) {
  const now = Date.now();
  let rec = hits.get(ip);
  if (!rec || now - rec.start > WINDOW) {
    rec = { start: now, count: 0 };
    hits.set(ip, rec);
    // opportunistic cleanup
    if (hits.size > 10000) {
      for (const [k, v] of hits) if (now - v.start > WINDOW) hits.delete(k);
    }
  }
  rec.count++;
  return rec.count > DAILY_LIMIT;
}

function corsHeaders(request) {
  const origin = request.headers.get("Origin") || "";
  const allow = ALLOWED_ORIGINS.has(origin) ? origin : "https://dravix-ai.pages.dev";
  return {
    "Access-Control-Allow-Origin": allow,
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type",
    "Access-Control-Max-Age": "86400",
    "Vary": "Origin",
    "Content-Type": "application/json",
  };
}

function json(data, status, headers) {
  return new Response(JSON.stringify(data), { status, headers });
}

const SYSTEM_PROMPT =
  "You are DRAVIX AI — a sharp, concise coding assistant. " +
  "You help users write, debug, and explain code. " +
  "Be direct and practical. Use markdown code blocks for code. " +
  "Keep answers focused; expand only when asked.";

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const headers = corsHeaders(request);

    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers });
    }

    if (url.pathname === "/api/health") {
      return json({ ok: true, model: MODEL, service: "dravix-api" }, 200, headers);
    }

    if (url.pathname !== "/api/chat" || request.method !== "POST") {
      return json({ error: "not_found" }, 404, headers);
    }

    const ip = request.headers.get("cf-connecting-ip") || "unknown";
    if (limited(ip)) {
      return json(
        {
          error: "rate_limited",
          message:
            "Free demo limit reached for today. Add your own API key in settings for unlimited use.",
        },
        429,
        headers
      );
    }

    let body;
    try {
      body = await request.json();
    } catch {
      return json({ error: "bad_json" }, 400, headers);
    }

    const raw = Array.isArray(body?.messages) ? body.messages : [];
    if (!raw.length) return json({ error: "messages_required" }, 400, headers);

    const messages = raw.slice(-MAX_MESSAGES).map((m) => ({
      role: m.role === "assistant" ? "assistant" : "user",
      content: String(m.content ?? "").slice(0, MAX_CHARS),
    }));

    // ensure conversation starts with a user message for the model
    while (messages.length && messages[0].role !== "user") messages.shift();
    if (!messages.length) return json({ error: "messages_required" }, 400, headers);

    try {
      const out = await env.AI.run(MODEL, {
        messages: [{ role: "system", content: SYSTEM_PROMPT }, ...messages],
        max_tokens: 1200,
        temperature: 0.6,
      });
      const reply = typeof out?.response === "string" ? out.response : "";
      return json({ reply }, 200, headers);
    } catch (err) {
      return json(
        { error: "model_error", message: String(err?.message || err).slice(0, 300) },
        500,
        headers
      );
    }
  },
};

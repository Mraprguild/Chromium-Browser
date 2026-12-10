const GOOGLE_LOOKUP = "https://safebrowsing.googleapis.com/v5/urls:search";

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "x-content-type-options": "nosniff",
    },
  });
}

export default {
  async fetch(request, env) {
    const requestUrl = new URL(request.url);
    if (request.method === "GET" && requestUrl.pathname === "/health") {
      return json({ ok: true, service: "mraprguild-safe-browsing" });
    }
    if (requestUrl.pathname !== "/check") return env.ASSETS.fetch(request);
    if (request.method !== "POST") return json({ error: "method_not_allowed" }, 405);
    if (!env.GOOGLE_SAFE_BROWSING_API_KEY) {
      return json({ error: "backend_not_configured" }, 503);
    }
    const length = Number(request.headers.get("content-length") || 0);
    if (length > 4096) return json({ error: "request_too_large" }, 413);

    let body;
    try {
      body = await request.json();
    } catch (_) {
      return json({ error: "invalid_json" }, 400);
    }
    if (typeof body.url !== "string" || body.url.length > 2048) {
      return json({ error: "invalid_url" }, 400);
    }

    let checkedUrl;
    try {
      checkedUrl = new URL(body.url);
      if (!["http:", "https:"].includes(checkedUrl.protocol) ||
          !checkedUrl.hostname || checkedUrl.username || checkedUrl.password) {
        throw new Error("unsupported_url");
      }
    } catch (_) {
      return json({ error: "invalid_url" }, 400);
    }

    let response;
    try {
      const upstream = new URL(GOOGLE_LOOKUP);
      upstream.searchParams.set("key", env.GOOGLE_SAFE_BROWSING_API_KEY);
      upstream.searchParams.append("urls[]", checkedUrl.href);
      response = await fetch(upstream, {
        method: "GET",
        headers: { "accept": "application/json" },
      });
    } catch (_) {
      return json({ error: "google_unavailable" }, 502);
    }
    if (!response.ok) return json({ error: "google_lookup_failed" }, 502);

    let result;
    try {
      result = await response.json();
    } catch (_) {
      return json({ error: "invalid_google_response" }, 502);
    }
    const matches = Array.isArray(result.threats) ? result.threats : [];
    return json({
      safe: matches.length === 0,
      threatTypes: [...new Set(matches.flatMap((match) => Array.isArray(match.threatTypes) ? match.threatTypes : []).filter(Boolean))],
    });
  },
};

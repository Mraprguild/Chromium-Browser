const GOOGLE_LOOKUP = "https://safebrowsing.googleapis.com/v5/urls:search";
const WORLDNEWS_LOOKUP = "https://api.worldnewsapi.com/top-news";

function json(data, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "x-content-type-options": "nosniff",
      ...extraHeaders,
    },
  });
}

async function getWorldNews(request, env, requestUrl) {
  if (!env.WORLDNEWS_API_KEY) return json({ error: "worldnews_not_configured" }, 503);
  const country = (requestUrl.searchParams.get("country") || "in").toLowerCase();
  const language = (requestUrl.searchParams.get("language") || "en").toLowerCase();
  if (!/^[a-z]{2}$/.test(country) || !/^[a-z]{2}$/.test(language)) {
    return json({ error: "invalid_news_region" }, 400);
  }
  const cacheKey = new Request(`https://mraprguild-news-cache.invalid/${country}/${language}`);
  try {
    const cached = await caches.default.match(cacheKey);
    if (cached) return cached;
  } catch (_) {}

  let upstream;
  try {
    const endpoint = new URL(WORLDNEWS_LOOKUP);
    endpoint.searchParams.set("source-country", country);
    endpoint.searchParams.set("language", language);
    endpoint.searchParams.set("max-news-per-cluster", "1");
    upstream = await fetch(endpoint, {
      method: "GET",
      headers: { "accept": "application/json", "x-api-key": env.WORLDNEWS_API_KEY },
    });
  } catch (_) {
    return json({ error: "worldnews_unavailable" }, 502);
  }
  if (!upstream.ok) {
    if (upstream.status === 402 || upstream.status === 429) {
      return json({ error: upstream.status === 402 ? "worldnews_quota_exhausted" : "worldnews_rate_limited" }, upstream.status);
    }
    if (upstream.status === 401 || upstream.status === 403) {
      return json({ error: "worldnews_key_rejected" }, 502);
    }
    return json({ error: "worldnews_request_failed" }, 502);
  }

  let payload;
  try {
    payload = await upstream.json();
  } catch (_) {
    return json({ error: "worldnews_invalid_response" }, 502);
  }
  const clusters = Array.isArray(payload.top_news) ? payload.top_news : [];
  const articles = clusters.flatMap((cluster) => Array.isArray(cluster.news) ? cluster.news : [])
    .filter((article) => article && typeof article.title === "string" && typeof article.url === "string")
    .map((article) => {
      let source = "News";
      try { source = new URL(article.url).hostname.replace(/^www\./, ""); } catch (_) {}
      return {
        title: article.title.slice(0, 240),
        summary: String(article.summary || article.text || "").replace(/\s+/g, " ").slice(0, 220),
        url: article.url,
        image: typeof article.image === "string" && article.image.startsWith("https://") ? article.image : "",
        publishedAt: String(article.publish_date || "").slice(0, 32),
        source,
      };
    }).slice(0, 8);

  const headers = {
    "cache-control": "public, max-age=1800",
    "access-control-allow-origin": "*",
    "x-news-provider": "World News API",
  };
  const response = json({ ok: true, country, language, articles }, 200, headers);
  try { await caches.default.put(cacheKey, response.clone()); } catch (_) {}
  return response;
}

export default {
  async fetch(request, env) {
    const requestUrl = new URL(request.url);
    if (request.method === "GET" && requestUrl.pathname === "/health") {
      return json({ ok: true, service: "mraprguild-safe-browsing", worldNewsConfigured: Boolean(env.WORLDNEWS_API_KEY) });
    }
    if (requestUrl.pathname === "/news") {
      if (request.method !== "GET") return json({ error: "method_not_allowed" }, 405);
      return getWorldNews(request, env, requestUrl);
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

# Mraprguild Safe Browsing Worker

This Cloudflare Worker serves a small static status page from `public/` and keeps the Google Safe Browsing API key on the server. The Android app sends the URL it is about to load to the configured `/check` endpoint. The Worker calls Google's current v5 `urls.search` API and returns only a safe/unsafe verdict and threat categories.

## Deploy

1. Create or select a Google Cloud project, enable the Safe Browsing API, and create an API key. Restrict the key to the Safe Browsing API. Do not put the API key in Android source, app preferences, or a public GitHub file.
2. Install Wrangler and authenticate to your Cloudflare account with `npx wrangler login`.
3. From this directory run `npx wrangler secret put GOOGLE_SAFE_BROWSING_API_KEY`, then paste the key into Wrangler's hidden prompt.
4. Deploy with `npx wrangler deploy`. Wrangler reads `wrangler.toml`, uploads `public/` as static assets, and deploys `src/index.js` as the Worker.
5. The Worker URL will look like `https://mraprguild-safe-browsing.<your-subdomain>.workers.dev`. Open the base URL to see the static status page, or `/health` to confirm the API Worker is alive.
6. In Mraprguild Browser, open **Settings → Privacy & Security → Google Safe Browsing**, enter the Worker URL plus `/check`, enable checks, and save.
7. Deploy this as **Cloudflare Workers Static Assets**, not a Cloudflare Pages static-site build. If using a Git-connected Worker build, set the project root to this directory and the deploy command to `npx wrangler deploy`; do not set a separate Pages output directory. The `[assets]` block in `wrangler.toml` points to `./public`.
8. Set a Cloudflare rate limit for the `/check` route and monitor Google API quotas. This public endpoint can otherwise be called by anyone who discovers its URL.

When the backend is enabled, a flagged site shows a warning and requires an explicit choice to continue. If the backend cannot be reached, navigation is held and the user can either retry later or explicitly continue. When disabled, normal browser navigation continues without a lookup.

## API and privacy notes

Google Safe Browsing is for non-commercial use. Google's documentation directs commercial URL-checking use cases to Web Risk. The `urls.search` method receives the URL in plaintext, so each checked URL is disclosed to the configured Worker and Google. Keep Safe Browsing disabled if you do not want URLs sent to that service. Google warns that its classifications may have false positives and false negatives; this feature labels matches as suspected risks. See Google's [Safe Browsing v5 API overview](https://developers.google.com/safe-browsing/reference) and [appropriate use guidance](https://developers.google.com/safe-browsing/reference/Appropriate.Usage).


## World News API setup

The Worker exposes `GET /news` and proxies to World News API's Top News endpoint for India in English. The API key is kept server-side as the Cloudflare Worker secret `WORLDNEWS_API_KEY`; it must never be added to Android source, app preferences, or public GitHub files. Add the secret from Cloudflare Worker settings or run `npx wrangler secret put WORLDNEWS_API_KEY` from this directory, then deploy with `npx wrangler deploy`. The endpoint returns a cached, limited set of headlines, summaries, publisher links, and attribution. Check `GET /health` for `worldNewsConfigured` before expecting live results.

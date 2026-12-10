# Mraprguild Safe Browsing backend

This Cloudflare Worker keeps the Google Safe Browsing API key on the server. The Android app sends the URL it is about to load to the configured `/check` endpoint. The Worker calls Google's current v5 `urls.search` API and returns only a safe/unsafe verdict and threat categories.

## Deploy

1. Create or select a Google Cloud project, enable the Safe Browsing API, and create an API key. Restrict the key to the Safe Browsing API. Do not put the API key in Android source, app preferences, or a public GitHub file.
2. Install Wrangler and authenticate to your Cloudflare account.
3. From this directory run `npx wrangler secret put GOOGLE_SAFE_BROWSING_API_KEY`, then paste the key into Wrangler's hidden prompt.
4. Deploy with `npx wrangler deploy`. The Worker URL will look like `https://mraprguild-safe-browsing.<your-subdomain>.workers.dev`.
5. In Mraprguild Browser, open **Settings → Privacy & Security → Google Safe Browsing**, enter the Worker URL plus `/check`, enable checks, and save. The optional `/health` URL can confirm the Worker is deployed.
6. Set a Cloudflare rate limit for the `/check` route and monitor Google API quotas. This public endpoint can otherwise be called by anyone who discovers its URL.

When the backend is enabled, a flagged site shows a warning and requires an explicit choice to continue. If the backend cannot be reached, navigation is held and the user can either retry later or explicitly continue. When disabled, normal browser navigation continues without a lookup.

## API and privacy notes

Google Safe Browsing is for non-commercial use. Google's documentation directs commercial URL-checking use cases to Web Risk. The `urls.search` method receives the URL in plaintext, so each checked URL is disclosed to the configured Worker and Google. Keep Safe Browsing disabled if you do not want URLs sent to that service. Google warns that its classifications may have false positives and false negatives; this feature labels matches as suspected risks. See Google's [Safe Browsing v5 API overview](https://developers.google.com/safe-browsing/reference) and [appropriate use guidance](https://developers.google.com/safe-browsing/reference/Appropriate.Usage).

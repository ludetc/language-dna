# LanguageDNA Cloudflare Worker AI Proxy

Proxies LanguageDNA's two backend AI calls from Cloudflare Workers so API keys never ship inside the Android APK:

1. **`POST /v1/translate`** — OpenAI Responses API (`gpt-6-sol` by default) to translate native-language sentences into the target language (supports single and batch translation).
2. **`POST /v1/tts`** — ElevenLabs Text-to-Speech (`eleven_v4` by default, switchable to `eleven_v3`) to speak target-language sentences, including Moroccan Darija.
3. **`GET /health`** — Lightweight status check.

## Security Model

Every `/v1/*` request requires HMAC-SHA256 signing and is locked to the Android app:

- Rejects browser cross-origin requests (`Origin` header present).
- Checks `X-App-Id` equals `com.ludet.language_dna` (`ALLOWED_APP_ID`).
- Checks `X-Timestamp` (Unix seconds) is within a 5-minute replay window.
- Verifies `X-Signature` = `HMAC-SHA256(APP_AUTH_SECRET, "${METHOD}\n${PATH}\n${TIMESTAMP}\n${SHA256(BODY)}")` in constant time via Web Crypto.

## Setup & Deploy

```bash
cd worker
npm install
```

Generate a strong shared secret for your app:

```powershell
# PowerShell
-join ((1..32) | ForEach-Object { "{0:x2}" -f (Get-Random -Maximum 256) })
```

Set the 3 Cloudflare secrets:

```bash
npx wrangler secret put OPENAI_API_KEY
npx wrangler secret put ELEVENLABS_API_KEY
npx wrangler secret put APP_AUTH_SECRET
```

Deploy to Cloudflare:

```bash
npm run deploy
```

## Local Development

1. Copy `.dev.vars.example` to `.dev.vars` and fill in your 3 secrets.
2. Run `npm run dev`.
3. Run unit tests: `npm test`.

## Connecting the Android App

Either:
- Add these to your root `local.properties` (gitignored) so they are compiled into `BuildConfig` defaults:
  ```properties
  worker.baseUrl=https://languagedna-ai-proxy.<your-subdomain>.workers.dev
  worker.appSecret=<same-APP_AUTH_SECRET>
  ```
- Or enter the Worker URL and App Auth Secret directly in the app's **Settings** screen.

## Moroccan Darija Notes

- ElevenLabs expects `language_code: "ar"` for Arabic dialects; the Worker automatically normalizes `ary`, `ar-MA`, `darija`, and `Moroccan Arabic` to `"ar"`.
- Both `eleven_v4` (default) and `eleven_v3` support Arabic/Darija. You can switch models in `wrangler.toml` (`ELEVENLABS_MODEL_ID`) or from the Android app's **Settings** screen.
- For the most authentic accent, pick a Moroccan Darija voice from the ElevenLabs Voice Library and assign its Voice ID to your Darija language profile in the app's **Languages** screen.

# NOETRAX Gemini gateway

This Worker keeps the Gemini API key off the Android APK and GitHub source.

## Required Cloudflare secrets

Create a Cloudflare account and a Worker named `noetrax-ai-gateway`. From the Worker settings, add these **encrypted secrets**:

- `GEMINI_API_KEY`: the key created in Google AI Studio.
- `NOETRAX_OWNER_PASSWORD`: a new, long random password used only by NOETRAX to authenticate to this private gateway.

Do not commit either value, paste either value into GitHub, or send either value in chat. Do not reuse your Google or email password.

Set the optional variable `GEMINI_MODEL` to a model available to your AI Studio project (the checked-in default is `gemini-2.5-flash`).

## Deploy

Install Wrangler on a computer, or use the Cloudflare dashboard editor to create the Worker from `src/index.js`. If using Wrangler:

```sh
npx wrangler login
npx wrangler secret put GEMINI_API_KEY
npx wrangler secret put NOETRAX_OWNER_PASSWORD
npx wrangler deploy
```

The deployed service exposes:
- `GET /health` — non-secret health check.
- `POST /chat` — requires header `x-noetrax-owner-password` and JSON body `{"message":"..." }`.

The Android client stores the Worker URL and owner password encrypted with Android Keystore. The Gemini key remains only in Cloudflare Worker secrets.

## Current limitation

This source is prepared but is **not deployed**. A Cloudflare account and the two secret values must be configured by the owner before the assistant can answer. Never add the Gemini key to Android resources, BuildConfig, Gradle properties committed to Git, or the APK.

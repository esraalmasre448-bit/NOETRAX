# WORM GPT — private commander gateway

This Worker is a private backend for the owner-only RANEEMATRONIX app. It keeps provider credentials out of the APK.

## Secrets (Cloudflare Worker encrypted secrets)
- `GEMINI_API_KEY`: Google AI Studio API key.
- `WORM_OWNER_PASSWORD`: a unique random password of at least 32 characters. Do not reuse account passwords.
- Optional variable: `GEMINI_MODEL` (defaults to `gemini-2.5-flash`).

Never commit secrets or paste them into chat/GitHub. The Android app stores the owner gateway password encrypted with Android Keystore.

## Deploy
From Cloudflare dashboard, create Worker `worm-gpt-gateway`, paste `src/index.js`, add the two encrypted secrets, and deploy. Or use Wrangler:
```sh
npx wrangler secret put GEMINI_API_KEY
npx wrangler secret put WORM_OWNER_PASSWORD
npx wrangler deploy
``

## Endpoints
- `GET /health`: liveness/configuration status.
- `POST /chat`: JSON `{"message":"..."}`, authenticated by `x-worm-owner-password`. A planner chooses up to three specialist roles, invokes them in parallel, and a commander synthesis call combines their reports.
- `POST /analyze`: multipart form with `file` and optional `message`. Images, video, audio, PDF, text, CSV, JSON and source files (up to 20 MB) are uploaded to Gemini Files API for analysis.

## Important implementation truth
The specialist agents are role-isolated calls to the same configured Gemini model, not ten independent model providers. They do not have direct access to other Android apps or phone files. They can only act through explicit, implemented tools and permissions.

After analysis, the Worker attempts to delete the temporary Gemini-hosted file. If deletion fails, provider-side expiry remains the fallback. Review Google's current retention terms before sending sensitive content. Do not upload private medical, financial, identity, or third-party data without considering the consequences.

### APK handling — not yet a full APK lab
For APKs, this Worker currently calculates SHA-256 and reports that deeper static analysis is not configured. It does NOT execute, decompile, patch, re-sign or build APKs. The next backend milestone is an isolated disposable analyzer/build runner with APKTool/JADX/aapt/apksigner, strict CPU/memory/time limits, no network by default, and owner-authorized source/project inputs. Never execute an unknown APK on the phone or gateway Worker.

## Limits
- 20 MB upload cap for this first iteration.
- Provider quotas, model availability, retention and pricing depend on the owner's Google account and current AI Studio terms.
- No always-on background execution, arbitrary phone control, or automatic installation.

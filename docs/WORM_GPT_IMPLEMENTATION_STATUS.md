# WORM GPT — implementation status

## Intended role
WORM GPT is the contrarian supreme commander inside the private RANEEMATRONIX owner app. It plans a request, selects specialist roles, dispatches bounded subtasks, gathers reports, and synthesizes a final answer.

## First implementation delivered in this branch
- Owner-only Android UI entry for WORM GPT.
- HTTPS gateway client; gateway password encrypted using Android Keystore.
- Cloudflare Worker source with a private owner-password gate and Gemini provider key kept server-side.
- Planner selects up to three specialist roles from DEV AI, CYBER AI, SECURITY AI, APP LAB AI, DATABASE AI, GAME AI, ROBOTICS AI, RESEARCH AI, DATA AI, and SUHRIM AI.
- Specialist role calls run in parallel and the commander synthesizes their reports.
- Android system document picker for owner-selected images, videos, audio, PDF, text, CSV, JSON, and source files up to 20 MB.
- Gemini Files API media/document analysis route.
- APK upload currently returns only file size/name and SHA-256; it does not decompile, execute, modify, rebuild or sign APKs.

## Architecture truth
The specialist roles in this version are separate role prompts using the same configured Gemini model, not ten independent model providers. Direct authority over Android applications, background services, or the other app modules is not present until each module exposes a real authenticated tool API and permission contract.

## Automated checks
- GitHub Actions validates Android compilation, Worker JavaScript syntax, owner authentication, malformed requests, message limits, and safe APK metadata intake. Passing CI does not replace deployment or real-device testing.
- Gemini temporary file uploads are deleted after analysis when the provider API permits; automatic expiry is the fallback.

## Required owner setup
1. Deploy `backend/worm-gpt-worker` as a Cloudflare Worker named `worm-gpt-gateway`.
2. Add encrypted Worker secrets `GEMINI_API_KEY` and `WORM_OWNER_PASSWORD` (unique random password, at least 32 characters).
3. Keep the Worker URL and owner password private; enter them in the app's WORM GPT settings.
4. Verify `GET /health`, then test chat and a harmless sample image.

## Not yet implemented / not verified
- Worker deployment and end-to-end provider test.
- Independent provider/model instances for each specialist.
- Authenticated command APIs for each app module and a complete task/audit queue.
- Full APK lab: JADX/APKTool/aapt static analysis, isolated sandbox execution, source reconstruction/modification, reproducible rebuild, APK signing and installation. This needs a separate disposable build runner, strict resource/network limits, explicit owner authorization, and an owner-controlled signing key.
- Real-device testing and final signed APK release.

## Safety and privacy
No silent access to phone files. The owner selects every file with Android's picker. Unknown APKs are never run on the phone or gateway. Uploaded sensitive content is sent to the configured AI provider; review current provider retention terms before sending private data. All actions that affect the device or external accounts must be implemented as explicit tools and require confirmation where consequential.

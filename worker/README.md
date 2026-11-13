# NOETRAX Central Server

Cloudflare Worker backend for NOETRAX. It is designed to start without enabling Firebase Blaze billing.

## Endpoints

- `GET /health`: public liveness check; exposes no account information.
- `GET /v1/status`: owner-only endpoint. Send the current Firebase Authentication ID token in `Authorization: Bearer <ID_TOKEN>`.

The Worker verifies Firebase ID-token signature against Google's published Secure Token JWKs, plus issuer, audience, algorithm, expiry, and owner UID. No Firebase service-account key is needed.

## Local validation

```sh
npm install
npm run check
```

## Deploy from GitHub Actions

1. Create/sign in to a Cloudflare account and open the Workers & Pages area.
2. In Cloudflare, create an API token with permission to edit Workers for the NOETRAX account, and copy the account ID.
3. In GitHub repository Settings > Secrets and variables > Actions, add:
   - `CLOUDFLARE_API_TOKEN`
   - `CLOUDFLARE_ACCOUNT_ID`
4. Never paste these values into chat, source code, or the APK.
5. Open Actions > Deploy NOETRAX Central Server > Run workflow.
6. After a successful deployment, copy the generated Worker URL. The Android app still needs that URL configured before it can call the server.

The Worker name and non-secret Firebase identifiers are already in `wrangler.toml`.

## Security status

- The status endpoint is restricted to the single owner UID.
- Invalid, expired, wrong-project, or non-owner tokens are rejected.
- Firestore client rules are not changed by this Worker.
- AI, WhatsApp Business, Sehati, and Sham Cash are deliberately reported as disabled until configured and tested.
- Persistent audit storage and write endpoints are not included yet.

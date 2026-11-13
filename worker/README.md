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

## Deploy

1. Sign in to Cloudflare and open Workers & Pages.
2. Connect the GitHub repository `esraalmasre448-bit/NOETRAX` as a Worker build source.
3. Set the root directory to `worker`, build command to `npm install && npm run check`, and deploy command to `npx wrangler deploy`.
4. The Worker name and non-secret Firebase identifiers are already in `wrangler.toml`.
5. After the first deployment, copy the generated Worker URL. The Android app still needs that URL configured before it can call the server.

For GitHub Actions deployment instead, store `CLOUDFLARE_API_TOKEN` and `CLOUDFLARE_ACCOUNT_ID` as repository Actions secrets. Never paste either value into chat or commit them.

## Security status

- The status endpoint is restricted to the single owner UID.
- Invalid, expired, wrong-project, or non-owner tokens are rejected.
- Firestore client rules are not changed by this Worker.
- AI, WhatsApp Business, Sehati, and Sham Cash are deliberately reported as disabled until configured and tested.
- Persistent audit storage and write endpoints are not included yet.

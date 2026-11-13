# NOETRAX Central Server

The central server runs on Cloudflare Workers so the project can start without enabling Firebase Blaze billing.

## Current endpoints

- `GET /health`: public liveness check. It does not expose account information.
- `GET /v1/status`: requires a Firebase Authentication ID token and allows only the configured owner UID. It reports AI, WhatsApp Business, Sehati, and Sham Cash as disabled until each integration is configured and tested.

The Worker verifies Firebase ID tokens against Google's published Secure Token signing keys. No Firebase service-account key is stored in the app or repository. Firestore client rules remain unchanged and deny access unless separately configured.

## Configure and deploy

1. Create/sign in to a Cloudflare account and open Workers & Pages.
2. Add GitHub repository `esraalmasre448-bit/NOETRAX` as a Worker build source, or configure GitHub Actions deployment after adding the two repository secrets `CLOUDFLARE_API_TOKEN` and `CLOUDFLARE_ACCOUNT_ID` in GitHub Settings > Secrets and variables > Actions.
3. Set the Worker root directory to `worker`, build command to `npm install && npm run check`, and deploy command to `npx wrangler deploy`.
4. The Worker configuration in `wrangler.toml` supplies the Firebase project ID and owner UID as non-secret identifiers.
5. After the first successful deployment, copy the Worker URL and configure the Android app endpoint. Do not paste API tokens or passwords into chat, source code, or the APK.

## Security and current limitations

- The Worker validates token signature, issuer, audience, expiry, and owner UID.
- Only the owner account is accepted.
- No external integration is reported active without real credentials and end-to-end verification.
- Persistent audit storage is intentionally not enabled yet; it will be added only after choosing a free storage binding and validating its access controls.
- Firestore rules are not opened by this change.
- Cloudflare deployment is not performed by CI unless deployment credentials are configured securely.

## Not enabled yet

AI, WhatsApp Business Cloud API, Sehati API, and Sham Cash API remain disabled.

# NOETRAX Central Server

This Firebase Cloud Functions v2 service is the trusted server boundary for NOETRAX.

## Current endpoints

- `getServerStatus`: authenticated owner-only status response. It explicitly reports external integrations as disabled until each provider is configured and tested.
- `recordOwnerEvent`: records a small allowlisted owner diagnostic event in Firestore using the Admin SDK.

Both endpoints require a Firebase Authentication ID token and enforce the fixed owner UID in server code. Firestore client rules remain deny-all; the Admin SDK writes server-side audit events without opening client access.

## Deploy

1. Confirm the Firebase project `noetrax` is on the Blaze plan. Cloud Functions deployment requires a billing-enabled project.
2. Install Node.js 20 and Firebase CLI.
3. From the repository root run `npm --prefix functions install`.
4. Authenticate with `firebase login` and run `firebase use noetrax`.
5. Run `npm --prefix functions run build`.
6. Deploy only the functions with `firebase deploy --only functions`.

Do not commit service-account JSON, provider API keys, or local `.env*` files. Add provider credentials later using Firebase Secret Manager and access them only from server functions.

## Not enabled yet

AI, WhatsApp Business Cloud API, Sehati API, and Sham Cash API are deliberately disabled. Do not mark them active until credentials, provider authorization, and end-to-end tests are complete.

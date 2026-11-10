# NOETRAX Security Baseline

## Current state
- The Android foundation does not yet initialize Firebase or connect to a backend.
- No Firebase project ID, Authentication configuration, Firestore schema, or trusted server endpoints have been supplied/configured in this repository.
- No API keys, service-account JSON, Sham Cash credentials, WhatsApp tokens, or signing keys belong in source control or inside the APK.

## Firestore rules
The repository includes `firestore.rules` with deny-by-default access. It is a safe placeholder, not a functional production policy. It intentionally blocks all client reads and writes.

**Do not deploy these placeholder rules as the final app rules.** Before Firebase is connected, define and test:
1. Authentication requirements and verified identity.
2. Role assignment from trusted custom claims or server-controlled records.
3. Per-user ownership checks for every document.
4. Server-only billing, subscription, payment-verification, and admin fields.
5. Appointment, message, and notification access boundaries.
6. Emulator security tests for allowed and denied cases.

## Payment safety
A screenshot, OCR result, or unverified device notification is not proof of payment. Subscription activation must require trusted provider confirmation or an audited human approval.

## Release gate
A successful debug APK build is not a production release. Production requires release signing, backend configuration, permission review, security tests, and device testing.

# RANEEMATRONIX — Firestore data model (draft)

Status: owner-only Firestore rules and emulator tests have been added on the `feature/firestore-owner-only` branch; **not deployed to Firebase**. Firebase Authentication remains the identity provider. The project is configured for a single owner UID only. Do not treat this owner-only design as a multi-user production design.

## Principles
- Every user-owned document lives below `users/{uid}`; derive `uid` from the authenticated session, never from user input.
- Keep secrets, passwords, API keys, signing material, recovery phrases, and raw credentials out of Firestore.
- Store timestamps as Firestore Timestamp, IDs as document IDs, and large artifacts in a separately secured object store (not document fields).
- Keep notification payload collection opt-in and minimal. The current notification listener stores encrypted events on-device only; this schema does not silently upload them.
- Use append-only audit/event records. Never store private message bodies or vault contents in audit logs.
- Firestore is a data store, not an execution engine. Long-running AI/build jobs require a trusted backend/worker and server-side authorization.

## Collections

### `users/{uid}`
Owner profile and non-secret preferences.
- `displayName`: string
- `createdAt`, `updatedAt`: Timestamp
- `locale`: string
- `preferences`: map of non-sensitive UI preferences

### `users/{uid}/tasks/{taskId}`
Orchestrator task envelope.
- `title`, `objective`: string
- `agentId`, `agentVersion`: string
- `status`: DRAFT | VALIDATING | AWAITING_APPROVAL | QUEUED | RUNNING | VERIFYING | SUCCEEDED | FAILED | CANCELLED
- `scope`: map; explicit targets and permitted operations
- `inputRefs`: array of references, never raw credentials
- `idempotencyKey`: string
- `createdAt`, `updatedAt`, `startedAt`, `finishedAt`: Timestamp (optional where not applicable)
- `summary`: string (optional)
- `errorCode`: string (optional)
- `verification`: map of test/evidence summaries (optional)
- `resourceUsage`: map (optional)

Subcollection `users/{uid}/tasks/{taskId}/events/{eventId}`:
- `type`, `message`: string
- `fromStatus`, `toStatus`: string (optional)
- `createdAt`: Timestamp
- `traceId`: string

### `users/{uid}/agents/{agentId}`
Versioned agent registry metadata only.
- `name`, `version`: string
- `capabilities`: array of strings
- `policyClass`: read_only | workspace_write | external_side_effect
- `enabled`: boolean
- `updatedAt`: Timestamp
Do not put executable code or provider secrets here.

### `users/{uid}/approvals/{approvalId}`
Explicit approval records.
- `taskId`, `actionSummary`, `targetSummary`: string
- `status`: PENDING | APPROVED | REJECTED | EXPIRED
- `createdAt`, `expiresAt`, `decidedAt`: Timestamp
- `decisionByUid`: string

### `users/{uid}/integrations/{integrationId}`
Connection metadata and user consent only.
- `provider`, `displayName`: string
- `enabled`: boolean
- `scopes`: array of strings
- `consentedAt`, `updatedAt`: Timestamp
OAuth refresh tokens and API keys must live in a trusted secret manager/backend, never in this document.

### `users/{uid}/auditEvents/{eventId}`
Append-only security and administrative trail.
- `eventType`, `actorUid`, `targetType`, `targetId`: string
- `createdAt`: Timestamp
- `result`: SUCCESS | DENIED | FAILED
- `details`: allowlisted non-secret map

### `users/{uid}/notificationEvents/{eventId}`
Optional cloud sync only after explicit user opt-in and privacy review.
- `sourcePackage`, `title`, `body`: string (minimize/omit body by default)
- `receivedAt`: Timestamp
- `syncConsentVersion`: string
Current release remains local-only; do not write this collection from the notification listener yet.


### `users/{uid}/conversations/{conversationId}`
WORM GPT conversation metadata.
- `title`, `lastMessagePreview`: string
- `createdAt`, `updatedAt`: Timestamp

Subcollection `users/{uid}/conversations/{conversationId}/messages/{messageId}`:
- `role`: user | assistant | system | agent
- `text`: string
- `attachmentRefs`: array of secured artifact references
- `createdAt`: Timestamp

### `users/{uid}/artifacts/{artifactId}`
Metadata only for objects stored in a separately secured object store.
- `name`, `mimeType`, `sha256`: string
- `sizeBytes`: integer
- `storagePath`: optional opaque object-store path
- `createdAt`: Timestamp
Do not store raw binary files in Firestore documents.

### `users/{uid}/projects/{projectId}`
DEV STUDIO / APP LAB project metadata.
- `name`, `platform`, `status`: string
- `createdAt`, `updatedAt`: Timestamp
- `artifactRefs`: array of secured object references
Project source files and APKs belong in a secured artifact store, not Firestore documents.

## Not implemented by this schema
Model inference, agent execution, remote device access, cyber scanning, build workers, vault encryption/key recovery, billing, and multi-user tenancy are not implemented merely by creating these collections. The Android client now has an initial Firestore repository and WORM conversation persistence, plus a workspace UI for basic task/project CRUD; this does not implement the execution engines. Each needs its own backend contract, threat model, and tests.

## Deployment checklist
1. Firebase project ID and owner UID have been supplied for the intended project; confirm the Firebase Authentication account is still active.
2. Run `npm install` then `npm run test:rules`; the emulator tests must pass before publishing.
3. Create the Firestore database in the Firebase Console if it does not already exist, choosing the intended region before production data is written.
4. Publish `firestore.rules` to project `noetrax` only after the emulator workflow passes and a Firebase deployment credential is configured.
5. Enable App Check after valid client attestation is configured.
6. Add indexes only when a real query requires them.
7. Keep notification cloud sync disabled until explicit opt-in UI and retention/deletion flows exist.

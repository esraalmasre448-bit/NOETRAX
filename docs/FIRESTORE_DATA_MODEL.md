# RANEEMATRONIX — Central Firebase data model

Status: implementation baseline for the single-owner Android application. The client uses Firebase Authentication for identity, Cloud Firestore for structured records, and Firebase Storage for private binary artifacts. The rules in this branch are testable source files; they are **not deployed** to Firebase.

## One database, one Firebase project

Project: `noetrax`

- **Cloud Firestore** stores profiles, task and project records, agent metadata, approvals, conversations, artifact metadata, integration settings, and append-only event records.
- **Firebase Storage** stores file bytes such as user-selected documents, images, videos, source archives, and APK artifacts.
- Both services are in the same Firebase project and are protected by owner-only rules.
- Firestore is not a file bucket and is not an execution engine. AI inference, device automation, builds, and long-running jobs require trusted backend services.

## Security principles

- Every client-owned record lives below `users/{uid}`; the UID is read from the authenticated Firebase session, never supplied by a screen or request.
- The current product is single-owner. Rules bind access to the configured owner UID and deny other accounts.
- Passwords, API keys, OAuth tokens, signing keys, recovery phrases, raw vault keys, and private key material must never be stored in Firestore or Storage metadata.
- Audit and message event records are append-only from the client.
- Binary files are private in Storage. Firestore stores only metadata and an opaque storage path; public download URLs are not persisted.
- Notification sync remains off unless the owner explicitly enables it and a retention/deletion policy is implemented.

## Implemented Firestore paths

### `users/{uid}`
Owner profile and non-secret preferences.
- `displayName`, `locale`, `preferences`
- `createdAt`, `updatedAt`

### `users/{uid}/tasks/{taskId}`
Task envelope and lifecycle.
- `title`, `objective`, `agentId`, `agentVersion`
- `status`: DRAFT | VALIDATING | AWAITING_APPROVAL | QUEUED | RUNNING | VERIFYING | SUCCEEDED | FAILED | CANCELLED
- `scope`, `inputRefs`, `idempotencyKey`
- `createdAt`, `updatedAt`, optional `startedAt`, `finishedAt`, `summary`, `errorCode`

Subcollection `events/{eventId}` records creation and status transitions. Task creation plus its first event, and status changes plus their event, are atomic Firestore operations.

### `users/{uid}/projects/{projectId}`
- `name`, `platform`, `status`, `artifactRefs`
- `createdAt`, `updatedAt`

### `users/{uid}/agents/{agentId}`
Registry metadata only: `name`, `version`, `capabilities`, `policyClass`, `enabled`, `updatedAt`.

### `users/{uid}/approvals/{approvalId}`
- `taskId`, `actionSummary`, `targetSummary`
- `status`: PENDING | APPROVED | REJECTED | EXPIRED
- `createdAt`, optional `expiresAt`, `decidedAt`, `decisionByUid`

### `users/{uid}/conversations/{conversationId}/messages/{messageId}`
Conversation metadata: `title`, `lastMessagePreview`, `createdAt`, `updatedAt`.
Message fields: `role`, `text`, `attachmentRefs`, `createdAt`.

### `users/{uid}/artifacts/{artifactId}`
Metadata only: `name`, `mimeType`, `sizeBytes`, `sha256`, `storagePath`, `createdAt`.
The Android artifact repository uploads files up to 20 MB to the matching private Storage path and resolves download URLs only when requested.

### `users/{uid}/integrations/{integrationId}`
Connection metadata and consent only: `provider`, `displayName`, `enabled`, `scopes`, `updatedAt`. Provider credentials remain in a trusted secret manager/backend.

### `users/{uid}/auditEvents/{eventId}`
Append-only audit records: `eventType`, `actorUid`, `targetType`, `targetId`, `createdAt`, `result`, `details`. Never include private message bodies or secrets.

### `users/{uid}/notificationEvents/{eventId}`
Optional cloud sync only after explicit consent: `sourcePackage`, `title`, optional `body`, `receivedAt`, `syncConsentVersion`. The current notification listener remains local-first.

## Private Firebase Storage layout

`users/{uid}/artifacts/{artifactId}/{fileName}`

- Owner-only reads and new uploads.
- Maximum object size: 20 MB.
- The owner may upload, replace, read, and delete their own artifacts. The Android repository removes the Storage object and its Firestore metadata together when the delete operation is requested.
- The app generates a new UUID path for each upload.
- No public download links are stored in Firestore.
- Upload metadata includes MIME type and SHA-256; the Firestore metadata document is created only after the upload succeeds.

## Planned modules — not yet connected to this schema

The Android assistant now supports speech recognition and spoken WORM GPT replies after the owner explicitly invokes it and grants microphone permission; voice user/assistant turns are saved in the normal conversation messages when Firestore is available. It does not listen for a background wake word or execute device actions. The following domains still need their own repository methods, screens, backend contracts, and security tests before they can be called operational: device sessions, persisted voice command history, lab runs, build jobs, workspace source files, remote device actions, vault key management, billing, and external AI/provider orchestration. Do not write these into arbitrary collections; add explicit schema and rules for each module when implemented.

## Deployment checklist

1. Confirm the Firestore database and default Storage bucket exist in Firebase project `noetrax`.
2. Run `npm install` and `npm run test:rules`; both Firestore and Storage emulator tests must pass.
3. Review the configured owner UID and ensure the corresponding Firebase Authentication account is active.
4. Publish Firestore rules and Storage rules only after tests pass.
5. Enable App Check only after valid Android attestation is configured and verified.
6. Configure retention, export/backup, and recovery procedures before storing irreplaceable files.
7. Do not treat successful Android CI as proof that Firebase rules have been deployed or that every application module is complete.

# RANEEMATRONIX — Product Architecture

## Product contract
RANEEMATRONIX is a native Android control surface for a modular intelligence and engineering platform. The Android app is the client; privileged computation, long-running jobs, model routing, build workers, and durable shared data belong in separately authenticated services when implemented.

## Core layers
1. Android client — Compose UI, navigation, local encrypted preferences, explicit Android permission flows, status and job views.
2. Identity and authorization — Firebase Authentication retained for the existing project. Every backend operation validates the authenticated UID and server-side role; never trust a client-supplied role.
3. Central orchestrator — receives a typed task, checks policy and capability, plans steps, delegates to specialist agents, records provenance, and returns verified results.
4. Specialist engines — DEV, CYBER, APP, DATABASE, RESEARCH, DATA, GAME, ROBOTICS, and SUHRIM. Each declares capabilities, inputs, outputs, limits, and required approvals.
5. Execution workers — isolated build/test/sandbox workers; no arbitrary privileged execution on the Android UI process.
6. Storage — local encrypted storage first; cloud/hybrid storage only after backend, key ownership, retention, export, and recovery design exists.
7. Observability — append-only task events, explicit state transitions, error details, and resource accounting.

## Task lifecycle
DRAFT -> VALIDATING -> AWAITING_APPROVAL or QUEUED -> RUNNING -> VERIFYING -> SUCCEEDED, FAILED, or CANCELLED.
A task is never SUCCEEDED merely because a command was sent. The verifier must inspect produced artifacts or test evidence.

## Agent contract
Every agent declares a stable ID, display name, version, capabilities, accepted input schema, output schema, policy class, resource limits, timeout, and verification strategy. Agents cannot silently grant themselves capabilities or change authorization scope. Cross-agent handoff passes minimum required data and a trace ID.

## Approval classes
- Read-only/local: may run after user starts the task.
- Reversible workspace edits: preview diff and allow undo.
- External side effects (publishing, sending, account changes, payments, remote scans): require explicit confirmation and a visible target/scope.
- Disallowed: covert surveillance, credential theft, unauthorized access, destructive malware, or bypassing third-party security controls.

## Reliability requirements
- Idempotency key for retried jobs.
- Bounded retries with exponential backoff; no infinite loops.
- Cancellation propagated to child agents and workers.
- Structured errors with stable codes and user-safe messages.
- Tests for authorization, policy, cancellation, retry, and verifier failure.
- No secrets in logs, analytics, crash reports, or generated APK assets.

## Delivery sequence
1. Stabilize the Android shell and build pipeline.
2. Implement a local task model, task history, and explicit status states.
3. Define orchestrator and agent interfaces with deterministic test adapters.
4. Add a secured backend and job queue.
5. Integrate model providers through replaceable adapters and user-configurable policy.
6. Add isolated DEV build workers, then other specialist labs.
7. Add cloud/hybrid storage and operational monitoring after cost and security review.

## Honest capability rule
A screen marked قيد البناء is navigation/design only, not a working AI engine. Do not expose a run button until execution, permission checks, error handling, and result verification are implemented.

# RANEEMATRONIX — Agent Interface Draft

This defines the first stable conceptual contract. It does not claim that agents are already running.

## Agent descriptor
- id: immutable machine ID, e.g. dev, cyber, app-lab, database.
- name: localized display name.
- version: semantic version.
- capabilities: explicit list of operations.
- policyClass: read_only, workspace_write, external_side_effect.
- inputSchema and outputSchema: versioned structured contracts.
- limits: timeout, memory, CPU, file count, output size.
- verifier: tests or evidence required before success.

## Task envelope
- taskId, traceId, idempotencyKey
- ownerUid derived from verified authentication, never trusted from arbitrary client input
- agentId and agentVersion
- objective, scope, inputs
- approvalId when policy requires confirmation
- createdAt, deadline, status

## Result envelope
- taskId, status, summary
- artifacts with type, checksum, size, and safe retrieval reference
- verification with test names, outcomes, and evidence references
- warnings, errors, resourceUsage
- startedAt, finishedAt

## Initial agent registry (planned)
central, dev, cyber, security, app-lab, database, research, data, game, robotics, suhrim, qa.

## Invariants
1. An agent can only execute declared capabilities.
2. A task scope cannot expand silently during delegation.
3. Agents cannot approve their own external side effects.
4. The central orchestrator records every handoff and terminal state.
5. Verification failure means the task is not successful.

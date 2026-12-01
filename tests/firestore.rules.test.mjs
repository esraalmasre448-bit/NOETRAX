import { readFile } from "node:fs/promises";
import test, { before, after, beforeEach } from "node:test";
import assert from "node:assert/strict";
import {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} from "@firebase/rules-unit-testing";
import {
  addDoc,
  collection,
  deleteDoc,
  doc,
  getDoc,
  setDoc,
  updateDoc,
} from "firebase/firestore";

const PROJECT_ID = "noetrax";
const OWNER_UID = "ZZK2wGHUDmUXDcZlilVbEkeJj5v2";
const OTHER_UID = "not-the-owner";
let env;

function taskData(taskId, status, approvalId = null) {
  return {
    title: "Test task",
    objective: "Verify state transitions",
    agentId: "worm",
    agentVersion: "1",
    status,
    scope: {},
    inputRefs: [],
    idempotencyKey: taskId
  };
}

before(async () => {
  env = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules: await readFile("firestore.rules", "utf8") },
  });
});

after(async () => {
  await env.cleanup();
});

beforeEach(async () => {
  await env.clearFirestore();
});

test("owner can use the profile and every currently implemented data path", async () => {
  const db = env.authenticatedContext(OWNER_UID).firestore();
  const profile = doc(db, "users", OWNER_UID);
  await assertSucceeds(setDoc(profile, { displayName: "Owner" }));
  await assertSucceeds(setDoc(doc(db, "users", OWNER_UID, "tasks", "task-1"), taskData("task-1", "QUEUED")));
  await assertSucceeds(setDoc(doc(db, "users", OWNER_UID, "tasks", "task-1", "events", "event-1"), { type: "CREATED", message: "Created", toStatus: "QUEUED" }));
  await assertSucceeds(setDoc(doc(db, "users", OWNER_UID, "projects", "project-1"), { name: "private project" }));
  await assertSucceeds(setDoc(doc(db, "users", OWNER_UID, "agents", "worm"), { enabled: true, policyClass: "read_only" }));
  const { writeBatch } = await import("firebase/firestore");
  const taskApprovalBatch = writeBatch(db);
  taskApprovalBatch.set(doc(db, "users", OWNER_UID, "tasks", "approval-task"), taskData("approval-task", "AWAITING_APPROVAL"));
  taskApprovalBatch.set(doc(db, "users", OWNER_UID, "approvals", "approval-task"), {
    taskId: "approval-task", actionSummary: "Run approved task",
    targetSummary: "Owner workspace", status: "PENDING"
  });
  await assertSucceeds(taskApprovalBatch.commit());
  await assertSucceeds(setDoc(doc(db, "users", OWNER_UID, "integrations", "local"), { enabled: false }));
  await assertSucceeds(setDoc(doc(db, "users", OWNER_UID, "conversations", "chat-1"), { title: "WORM" }));
  await assertSucceeds(setDoc(doc(db, "users", OWNER_UID, "conversations", "chat-1", "messages", "message-1"), { role: "user", text: "hello" }));
  const artifact = doc(db, "users", OWNER_UID, "artifacts", "artifact-1");
  await assertSucceeds(setDoc(artifact, { name: "artifact.txt", mimeType: "text/plain", sizeBytes: 7, sha256: "a".repeat(64), storagePath: "users/private" }));
  await assertSucceeds(deleteDoc(artifact));
  await assertSucceeds(addDoc(collection(db, "users", OWNER_UID, "auditEvents"), { eventType: "TEST", actorUid: OWNER_UID, targetType: "task", targetId: "task-1", result: "SUCCESS", details: {} }));
  await assertSucceeds(addDoc(collection(db, "users", OWNER_UID, "notificationEvents"), { title: "Local opt-in event" }));
});

test("another signed-in account cannot access the owner's tree", async () => {
  const db = env.authenticatedContext(OTHER_UID).firestore();
  const ref = doc(db, "users", OWNER_UID, "projects", "demo");
  await assertFails(setDoc(ref, { name: "intrusion" }));
  await assertFails(getDoc(ref));
});

test("unauthenticated clients cannot access user data", async () => {
  const db = env.unauthenticatedContext().firestore();
  const ref = doc(db, "users", OWNER_UID, "profile", "main");
  await assertFails(setDoc(ref, { displayName: "anonymous" }));
  await assertFails(getDoc(ref));
});

test("unlisted paths and top-level collections are denied even to the owner", async () => {
  const db = env.authenticatedContext(OWNER_UID).firestore();
  await assertFails(setDoc(doc(db, "globalConfig", "settings"), { enabled: true }));
  await assertFails(getDoc(doc(db, "users", OWNER_UID, "vaultSecrets", "raw-key")));
  await assertFails(setDoc(doc(db, "users", OWNER_UID, "unknownCollection", "item"), { value: true }));
});

test("audit and message records are append-only from the client", async () => {
  const db = env.authenticatedContext(OWNER_UID).firestore();
  const audit = doc(db, "users", OWNER_UID, "auditEvents", "audit-1");
  const message = doc(db, "users", OWNER_UID, "conversations", "chat-1", "messages", "message-1");
  await assertSucceeds(setDoc(audit, { eventType: "TEST", actorUid: OWNER_UID, targetType: "task", targetId: "task-1", result: "SUCCESS", details: {} }));
  await assertSucceeds(setDoc(doc(db, "users", OWNER_UID, "conversations", "chat-1"), { title: "WORM" }));
  await assertSucceeds(setDoc(message, { role: "user", text: "hello" }));
  await assertFails(updateDoc(audit, { result: "FAILED" }));
  await assertFails(deleteDoc(audit));
  await assertFails(updateDoc(message, { text: "rewritten" }));
  await assertFails(deleteDoc(message));
});

test("owner cannot delete root profile or task records", async () => {
  const db = env.authenticatedContext(OWNER_UID).firestore();
  const profile = doc(db, "users", OWNER_UID);
  const task = doc(db, "users", OWNER_UID, "tasks", "task-1");
  await assertSucceeds(setDoc(profile, { displayName: "Owner" }));
  await assertSucceeds(setDoc(task, taskData("task-1", "QUEUED")));
  await assertFails(deleteDoc(profile));
  await assertFails(deleteDoc(task));
});

test("documented records reject unexpected fields and invalid enum values", async () => {
  const db = env.authenticatedContext(OWNER_UID).firestore();
  await assertFails(setDoc(doc(db, "users", OWNER_UID, "projects", "bad"), {
    name: "private project", unexpectedSecret: "must-not-be-stored"
  }));
  await assertFails(setDoc(doc(db, "users", OWNER_UID, "tasks", "bad"), {
    title: "task", status: "ROOT_ACCESS"
  }));
  await assertFails(setDoc(doc(db, "users", OWNER_UID, "approvals", "bad"), {
    status: "AUTO_APPROVED"
  }));
});

test("owner can use the centralized lab workspace, run, device, backup and vault catalog paths", async () => {
  const db = env.authenticatedContext(OWNER_UID).firestore();
  const workspace = doc(db, "users", OWNER_UID, "workspaces", "dev-1");
  await assertSucceeds(setDoc(workspace, {
    name: "DEV Studio", kind: "DEV", description: "Owner workspace",
    status: "ACTIVE", settings: {}
  }));
  await assertSucceeds(setDoc(doc(db, "users", OWNER_UID, "workspaces", "dev-1", "runs", "run-1"), {
    workspaceId: "dev-1", module: "DEV", operation: "assemble project",
    status: "QUEUED", requestedByUid: OWNER_UID, inputRefs: [], outputRefs: []
  }));
  await assertSucceeds(setDoc(doc(db, "users", OWNER_UID, "workspaces", "dev-1", "assets", "asset-1"), {
    workspaceId: "dev-1", name: "source.zip", mimeType: "application/zip",
    sizeBytes: 512, sha256: "b".repeat(64), storagePath: "users/owner/workspaces/dev-1/source.zip"
  }));
  await assertSucceeds(setDoc(doc(db, "users", OWNER_UID, "devices", "phone-1"), {
    deviceName: "Owner phone", platform: "ANDROID", appVersion: "1.0",
    enabled: true
  }));
  await assertSucceeds(setDoc(doc(db, "users", OWNER_UID, "backups", "backup-1"), {
    storagePath: "users/owner/backups/backup-1.zip", sizeBytes: 1024,
    sha256: "c".repeat(64), format: "ZIP_V1", status: "READY"
  }));
  await assertSucceeds(setDoc(doc(db, "users", OWNER_UID, "vaultItems", "vault-1"), {
    label: "Gemini API key", category: "API_TOKEN", secretReference: "secure-vault-ref-1"
  }));
});

test("workspace data rejects invalid modules, foreign actors and raw vault secret fields", async () => {
  const db = env.authenticatedContext(OWNER_UID).firestore();
  await assertFails(setDoc(doc(db, "users", OWNER_UID, "workspaces", "bad"), {
    name: "Unknown", kind: "ROOT", description: "", status: "ACTIVE"
  }));
  await assertFails(setDoc(doc(db, "users", OWNER_UID, "workspaces", "dev-1", "runs", "bad"), {
    workspaceId: "dev-1", module: "DEV", operation: "run",
    status: "QUEUED", requestedByUid: OTHER_UID
  }));
  await assertFails(setDoc(doc(db, "users", OWNER_UID, "vaultItems", "bad"), {
    label: "Token", category: "API_TOKEN", secretReference: "ref", rawSecret: "must-not-be-stored"
  }));
});

test("task transitions follow the server-side state machine", async () => {
  const db = env.authenticatedContext(OWNER_UID).firestore();
  const task = doc(db, "users", OWNER_UID, "tasks", "state-task");
  await assertSucceeds(setDoc(task, taskData("state-task", "QUEUED")));
  await assertFails(updateDoc(task, { status: "SUCCEEDED" }));
  await assertSucceeds(updateDoc(task, { status: "RUNNING" }));
  await assertFails(updateDoc(task, { status: "QUEUED" }));
  await assertSucceeds(updateDoc(task, { status: "VERIFYING" }));
  await assertSucceeds(updateDoc(task, { status: "SUCCEEDED" }));
  await assertFails(updateDoc(task, { status: "QUEUED" }));
});

test("approval decisions must atomically match the task outcome", async () => {
  const db = env.authenticatedContext(OWNER_UID).firestore();
  const task = doc(db, "users", OWNER_UID, "tasks", "approval-task");
  const approval = doc(db, "users", OWNER_UID, "approvals", "approval-task");
  const { writeBatch } = await import("firebase/firestore");
  const create = writeBatch(db);
  create.set(task, taskData("approval-task", "AWAITING_APPROVAL"));
  create.set(approval, {
    taskId: "approval-task", actionSummary: "Run task",
    targetSummary: "Workspace", status: "PENDING"
  });
  await assertSucceeds(create.commit());
  await assertFails(updateDoc(approval, {
    status: "APPROVED", decisionByUid: OWNER_UID, decidedAt: new Date()
  }));
  await assertFails(updateDoc(task, { status: "QUEUED" }));
  const batch = writeBatch(db);
  batch.update(task, { status: "QUEUED" });
  batch.update(approval, {
    status: "APPROVED", decisionByUid: OWNER_UID, decidedAt: new Date()
  });
  await assertSucceeds(batch.commit());
});


test("workspace runs require a linked approval and atomic approval before queueing", async () => {
  const db = env.authenticatedContext(OWNER_UID).firestore();
  const run = doc(db, "users", OWNER_UID, "workspaces", "dev-approval", "runs", "run-approval");
  const approval = doc(db, "users", OWNER_UID, "approvals", "approval-run");
  await assertFails(setDoc(run, {
    workspaceId: "dev-approval", module: "DEV", operation: "Build project",
    status: "AWAITING_APPROVAL", requestedByUid: OWNER_UID,
    inputRefs: [], outputRefs: []
  }));
  await assertFails(setDoc(run, {
    workspaceId: "dev-approval", module: "DEV", operation: "Build project",
    status: "AWAITING_APPROVAL", requestedByUid: OWNER_UID,
    inputRefs: [], outputRefs: [], approvalId: "missing-approval"
  }));

  const { writeBatch } = await import("firebase/firestore");
  const create = writeBatch(db);
  create.set(run, {
    workspaceId: "dev-approval", module: "DEV", operation: "Build project",
    status: "AWAITING_APPROVAL", requestedByUid: OWNER_UID,
    inputRefs: [], outputRefs: [], approvalId: "approval-run"
  });
  create.set(approval, {
    workspaceId: "dev-approval", runId: "run-approval",
    actionSummary: "Build project", targetSummary: "DEV workspace",
    status: "PENDING"
  });
  await assertSucceeds(create.commit());

  await assertFails(updateDoc(run, { status: "QUEUED" }));
  await assertFails(updateDoc(approval, {
    status: "APPROVED", decisionByUid: OWNER_UID, decidedAt: new Date()
  }));

  const decision = writeBatch(db);
  decision.update(run, { status: "QUEUED" });
  decision.update(approval, {
    status: "APPROVED", decisionByUid: OWNER_UID, decidedAt: new Date()
  });
  await assertSucceeds(decision.commit());

  await assertSucceeds(updateDoc(run, { status: "RUNNING" }));
  await assertFails(updateDoc(run, { status: "QUEUED" }));
  await assertSucceeds(updateDoc(run, { status: "VERIFYING" }));
  await assertSucceeds(updateDoc(run, { status: "SUCCEEDED" }));
  await assertFails(updateDoc(run, { status: "RUNNING" }));
});


test("task creation and its pending approval are atomic and decision is one-way", async () => {
  const db = env.authenticatedContext(OWNER_UID).firestore();
  const task = doc(db, "users", OWNER_UID, "tasks", "atomic-task");
  const approval = doc(db, "users", OWNER_UID, "approvals", "atomic-task");
  const { writeBatch } = await import("firebase/firestore");
  const create = writeBatch(db);
  create.set(task, taskData("atomic-task", "AWAITING_APPROVAL"));
  create.set(approval, {
    taskId: "atomic-task", actionSummary: "Run the task",
    targetSummary: "Owner workspace", status: "PENDING"
  });
  await assertSucceeds(create.commit());

  const decision = writeBatch(db);
  decision.update(task, { status: "QUEUED" });
  decision.update(approval, {
    status: "APPROVED", decisionByUid: OWNER_UID, decidedAt: new Date()
  });
  await assertSucceeds(decision.commit());
  await assertFails(updateDoc(approval, {
    status: "REJECTED", decisionByUid: OWNER_UID, decidedAt: new Date()
  }));
});

import { readFile } from "node:fs/promises";
import test, { before, after, beforeEach } from "node:test";
import assert from "node:assert/strict";
import {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} from "@firebase/rules-unit-testing";
import { doc, getDoc, setDoc } from "firebase/firestore";

const PROJECT_ID = "noetrax";
const OWNER_UID = "ZZK2wGHUDmUXDcZlilVbEkeJj5v2";
const OTHER_UID = "not-the-owner";
let env;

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

test("owner can read and write inside their own user tree", async () => {
  const db = env.authenticatedContext(OWNER_UID).firestore();
  const ref = doc(db, "users", OWNER_UID, "projects", "demo");
  await assertSucceeds(setDoc(ref, { name: "private project" }));
  const snapshot = await assertSucceeds(getDoc(ref));
  assert.equal(snapshot.data().name, "private project");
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

test("top-level collections outside users are denied even to the owner", async () => {
  const db = env.authenticatedContext(OWNER_UID).firestore();
  const ref = doc(db, "globalConfig", "settings");
  await assertFails(setDoc(ref, { enabled: true }));
  await assertFails(getDoc(ref));
});

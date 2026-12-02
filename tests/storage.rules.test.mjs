import { readFile } from "node:fs/promises";
import test, { before, after, beforeEach } from "node:test";
import assert from "node:assert/strict";
import {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} from "@firebase/rules-unit-testing";
import { deleteObject, getMetadata, ref, uploadBytes } from "firebase/storage";

const PROJECT_ID = "noetrax";
const OWNER_UID = "ZZK2wGHUDmUXDcZlilVbEkeJj5v2";
const OTHER_UID = "not-the-owner";
let env;

before(async () => {
  env = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    storage: { rules: await readFile("storage.rules", "utf8") },
  });
});

after(async () => {
  await env.cleanup();
});

beforeEach(async () => {
  await env.clearStorage();
});

test("owner can upload and read a private artifact under their own path", async () => {
  const storage = env.authenticatedContext(OWNER_UID).storage();
  const file = ref(storage, `users/${OWNER_UID}/artifacts/file-1/report.txt`);
  const bytes = new Uint8Array([78, 79, 69, 84, 82, 65, 88]);
  await assertSucceeds(uploadBytes(file, bytes, { contentType: "text/plain" }));
  const metadata = await assertSucceeds(getMetadata(file));
  assert.equal(metadata.size, bytes.length);
  assert.equal(metadata.contentType, "text/plain");
});

test("another account and unauthenticated clients cannot access owner artifacts", async () => {
  const ownerStorage = env.authenticatedContext(OWNER_UID).storage();
  const ownerFile = ref(ownerStorage, `users/${OWNER_UID}/artifacts/file-1/report.txt`);
  await assertSucceeds(uploadBytes(ownerFile, new Uint8Array([1]), { contentType: "text/plain" }));

  const otherStorage = env.authenticatedContext(OTHER_UID).storage();
  const otherFile = ref(otherStorage, `users/${OWNER_UID}/artifacts/file-1/report.txt`);
  await assertFails(getMetadata(otherFile));
  await assertFails(uploadBytes(ref(otherStorage, `users/${OWNER_UID}/artifacts/file-2/private.txt`), new Uint8Array([2]), { contentType: "text/plain" }));

  const anonymousStorage = env.unauthenticatedContext().storage();
  await assertFails(getMetadata(ref(anonymousStorage, `users/${OWNER_UID}/artifacts/file-1/report.txt`)));
});

test("owner can replace and delete their own artifact", async () => {
  const storage = env.authenticatedContext(OWNER_UID).storage();
  const file = ref(storage, `users/${OWNER_UID}/artifacts/file-1/report.txt`);
  await assertSucceeds(uploadBytes(file, new Uint8Array([1]), { contentType: "text/plain" }));
  await assertSucceeds(uploadBytes(file, new Uint8Array([2]), { contentType: "text/plain" }));
  await assertSucceeds(deleteObject(file));
  await assert.rejects(getMetadata(file), /object-not-found/);
});

test("uploads above 20 MB and paths outside artifacts are denied", async () => {
  const storage = env.authenticatedContext(OWNER_UID).storage();
  const oversized = new Uint8Array(20 * 1024 * 1024 + 1);
  await assertFails(uploadBytes(
    ref(storage, `users/${OWNER_UID}/artifacts/large/large.bin`),
    oversized,
    { contentType: "application/octet-stream" }
  ));
  await assertFails(uploadBytes(
    ref(storage, `users/${OWNER_UID}/private/secret.bin`),
    new Uint8Array([1]),
    { contentType: "application/octet-stream" }
  ));
});

test("malformed media types are rejected while common file media types are accepted", async () => {
  const storage = env.authenticatedContext(OWNER_UID).storage();
  await assertFails(uploadBytes(
    ref(storage, `users/${OWNER_UID}/artifacts/bad/invalid.bin`),
    new Uint8Array([1]),
    { contentType: "not-a-media-type" }
  ));
  await assertSucceeds(uploadBytes(
    ref(storage, `users/${OWNER_UID}/artifacts/image/image.png`),
    new Uint8Array([1]),
    { contentType: "image/png" }
  ));
  await assertSucceeds(uploadBytes(
    ref(storage, `users/${OWNER_UID}/artifacts/archive/archive.bin`),
    new Uint8Array([1]),
    { contentType: "application/octet-stream" }
  ));
});

import test from "node:test";
import assert from "node:assert/strict";
import { File } from "node:buffer";
import worker from "../src/index.js";

const password = "test-owner-password-that-is-long-enough-123456";
const env = { GEMINI_API_KEY: "test-key", WORM_OWNER_PASSWORD: password };

async function call(path, init = {}, bindings = env) {
  return worker.fetch(new Request("https://worm.test" + path, init), bindings);
}

test("health endpoint reports service status without exposing secrets", async () => {
  const response = await call("/health", {}, env);
  assert.equal(response.status, 200);
  const body = await response.json();
  assert.equal(body.ok, true);
  assert.equal(body.modelConfigured, true);
  assert.equal(JSON.stringify(body).includes(password), false);
});

test("chat endpoint rejects requests without owner authentication", async () => {
  const response = await call("/chat", {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ message: "hello" })
  });
  assert.equal(response.status, 401);
});

test("chat endpoint rejects malformed JSON after authentication", async () => {
  const response = await call("/chat", {
    method: "POST",
    headers: { "content-type": "application/json", "x-worm-owner-password": password },
    body: "{"
  });
  assert.equal(response.status, 400);
});

test("chat endpoint rejects empty and oversized messages", async () => {
  for (const message of ["", "x".repeat(12001)]) {
    const response = await call("/chat", {
      method: "POST",
      headers: { "content-type": "application/json", "x-worm-owner-password": password },
      body: JSON.stringify({ message })
    });
    assert.equal(response.status, 400);
  }
});

test("APK intake computes SHA-256 without executing the package", async () => {
  const form = new FormData();
  form.set("file", new File([new Uint8Array([1, 2, 3, 4])], "sample.apk", {
    type: "application/vnd.android.package-archive"
  }));
  const response = await call("/analyze", {
    method: "POST",
    headers: { "x-worm-owner-password": password },
    body: form
  });
  assert.equal(response.status, 200);
  const body = await response.json();
  assert.equal(body.analysisStatus, "metadata_only");
  assert.match(body.sha256, /^[a-f0-9]{64}$/);
  assert.match(body.answer, /لم يتم فكّه أو تشغيله/);
});

test("unknown routes return 404", async () => {
  const response = await call("/not-a-route");
  assert.equal(response.status, 404);
});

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

test("chat honors owner-selected specialist roles without an extra planning call", async () => {
  const originalFetch = globalThis.fetch;
  const calls = [];
  const outputs = [
    "DEV report: inspected the requested implementation.",
    "SECURITY report: reviewed the security boundary.",
    "GAME report: reviewed the interactive logic.",
    "WORM synthesis: all selected specialists agree."
  ];
  globalThis.fetch = async (input, init = {}) => {
    const url = String(input);
    calls.push({ url, body: JSON.parse(init.body || "{}") });
    if (!url.includes(":generateContent")) throw new Error("Unexpected provider URL");
    return new Response(JSON.stringify({
      candidates: [{ content: { parts: [{ text: outputs.shift() }] } }]
    }), { status: 200 });
  };

  try {
    const response = await call("/chat", {
      method: "POST",
      headers: { "content-type": "application/json", "x-worm-owner-password": password },
      body: JSON.stringify({
        message: "Review this implementation",
        agents: ["DEV AI", "SECURITY AI", "UNKNOWN AGENT", "GAME AI"]
      })
    });
    assert.equal(response.status, 200);
    const body = await response.json();
    assert.deepEqual(body.delegatedTo, ["DEV AI", "SECURITY AI", "GAME AI"]);
    assert.equal(body.agentResults.length, 3);
    assert.equal(calls.length, 4);
    assert.match(body.orchestration, /owner-selected/);
  } finally {
    globalThis.fetch = originalFetch;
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

test("model test endpoint requires owner authentication", async () => {
  const response = await call("/test", {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ challenge: "WORM_CONNECTION_TEST" })
  });
  assert.equal(response.status, 401);
});

test("model test endpoint performs a real provider inference", async () => {
  const originalFetch = globalThis.fetch;
  let providerCalls = 0;
  globalThis.fetch = async (input, init = {}) => {
    providerCalls++;
    assert.match(String(input), /:generateContent$/);
    assert.equal(init.headers["x-goog-api-key"], "test-key");
    return new Response(JSON.stringify({
      candidates: [{ content: { parts: [{ text: "WORM_OK" }] } }]
    }), { status: 200 });
  };

  try {
    const response = await call("/test", {
      method: "POST",
      headers: { "content-type": "application/json", "x-worm-owner-password": password },
      body: JSON.stringify({ challenge: "WORM_CONNECTION_TEST" })
    });
    assert.equal(response.status, 200);
    const body = await response.json();
    assert.equal(body.ok, true);
    assert.equal(body.modelResponded, true);
    assert.equal(body.model, "gemini-3.8-flash");
    assert.equal(providerCalls, 1);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("model test endpoint reports provider failures without claiming success", async () => {
  const originalFetch = globalThis.fetch;
  globalThis.fetch = async () => new Response(JSON.stringify({ error: { message: "provider unavailable" } }), { status: 503 });
  try {
    const response = await call("/test", {
      method: "POST",
      headers: { "content-type": "application/json", "x-worm-owner-password": password },
      body: JSON.stringify({ challenge: "WORM_CONNECTION_TEST" })
    });
    assert.equal(response.status, 502);
    const body = await response.json();
    assert.equal(body.ok, false);
    assert.equal(body.modelResponded, false);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("unknown routes return 404", async () => {
  const response = await call("/not-a-route");
  assert.equal(response.status, 404);
});


test("multimodal file route waits for ACTIVE state, analyzes, then deletes the temporary upload", async () => {
  const originalFetch = globalThis.fetch;
  const calls = [];
  globalThis.fetch = async (input, init = {}) => {
    const url = String(input);
    calls.push({ url, method: init.method || "GET" });
    if (url.endsWith("/upload/v1beta/files")) {
      return new Response("{}", { status: 200, headers: { "x-goog-upload-url": "https://upload.test/session" } });
    }
    if (url === "https://upload.test/session") {
      return new Response(JSON.stringify({ file: { name: "files/test-image", uri: "https://files.test/image", mimeType: "image/png" } }), { status: 200 });
    }
    if (url.endsWith("/v1beta/files/test-image") && (init.method || "GET") === "GET") {
      return new Response(JSON.stringify({ name: "files/test-image", state: "ACTIVE" }), { status: 200 });
    }
    if (url.includes(":generateContent")) {
      return new Response(JSON.stringify({ candidates: [{ content: { parts: [{ text: "A test image analysis." }] } }] }), { status: 200 });
    }
    if (url.endsWith("/v1beta/files/test-image") && init.method === "DELETE") {
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected mocked fetch: " + url);
  };

  try {
    const form = new FormData();
    form.set("message", "Describe the picture");
    form.set("file", new File([new Uint8Array([137, 80, 78, 71])], "sample.png", { type: "image/png" }));
    const response = await call("/analyze", {
      method: "POST",
      headers: { "x-worm-owner-password": password },
      body: form
    });
    assert.equal(response.status, 200);
    const body = await response.json();
    assert.equal(body.analysisStatus, "analyzed_by_model");
    assert.equal(body.answer, "A test image analysis.");
    assert.ok(calls.some(item => item.method === "DELETE" && item.url.endsWith("/v1beta/files/test-image")));
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("chat orchestrates selected specialist agents and returns their reports", async () => {
  const originalFetch = globalThis.fetch;
  const calls = [];
  const outputs = [
    JSON.stringify({ task: "Review this Kotlin module", agents: ["DEV AI", "SECURITY AI"] }),
    "DEV report: compilation and architecture findings.",
    "SECURITY report: permission and data handling findings.",
    "WORM synthesis: reviewed both specialist reports."
  ];
  globalThis.fetch = async (input, init = {}) => {
    const url = String(input);
    calls.push({ url, body: JSON.parse(init.body || "{}") });
    if (!url.includes(":generateContent")) throw new Error("Unexpected provider URL");
    const text = outputs.shift();
    return new Response(JSON.stringify({
      candidates: [{ content: { parts: [{ text }] } }]
    }), { status: 200, headers: { "content-type": "application/json" } });
  };

  try {
    const response = await call("/chat", {
      method: "POST",
      headers: { "content-type": "application/json", "x-worm-owner-password": password },
      body: JSON.stringify({ message: "Review my Kotlin module for reliability and security." })
    });
    assert.equal(response.status, 200);
    const body = await response.json();
    assert.deepEqual(body.delegatedTo, ["DEV AI", "SECURITY AI"]);
    assert.equal(body.agentResults.length, 2);
    assert.match(body.agentResults[0].result, /compilation and architecture/);
    assert.match(body.agentResults[1].result, /permission and data handling/);
    assert.match(body.answer, /both specialist reports/);
    assert.equal(calls.length, 4);
  } finally {
    globalThis.fetch = originalFetch;
  }
});


test("chat preserves successful specialist reports when one specialist fails", async () => {
  const originalFetch = globalThis.fetch;
  let callCount = 0;
  globalThis.fetch = async (input, init = {}) => {
    callCount++;
    if (!String(input).includes(":generateContent")) throw new Error("Unexpected provider URL");
    if (callCount === 2) {
      return new Response(JSON.stringify({ error: { message: "temporary provider failure" } }), { status: 503 });
    }
    const text = callCount === 1
      ? "DEV report: source structure reviewed."
      : "WORM synthesis: DEV report is available; SECURITY report failed.";
    return new Response(JSON.stringify({
      candidates: [{ content: { parts: [{ text }] } }]
    }), { status: 200 });
  };

  try {
    const response = await call("/chat", {
      method: "POST",
      headers: { "content-type": "application/json", "x-worm-owner-password": password },
      body: JSON.stringify({ message: "Review this project", agents: ["DEV AI", "SECURITY AI"] })
    });
    assert.equal(response.status, 200);
    const body = await response.json();
    assert.equal(body.status, "partial");
    assert.equal(body.agentResults.length, 2);
    assert.match(body.agentResults[0].result, /source structure/);
    assert.match(body.agentResults[1].error, /provider request failed/);
    assert.match(body.answer, /SECURITY report failed/);
    assert.equal(callCount, 3);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("chat does not claim success or call synthesis when every specialist fails", async () => {
  const originalFetch = globalThis.fetch;
  let callCount = 0;
  globalThis.fetch = async () => {
    callCount++;
    return new Response(JSON.stringify({ error: { message: "provider unavailable" } }), { status: 503 });
  };

  try {
    const response = await call("/chat", {
      method: "POST",
      headers: { "content-type": "application/json", "x-worm-owner-password": password },
      body: JSON.stringify({ message: "Analyze this project", agents: ["DEV AI", "SECURITY AI"] })
    });
    assert.equal(response.status, 502);
    const body = await response.json();
    assert.equal(body.status, "failed");
    assert.match(body.answer, /لم تُنجز المهمة/);
    assert.equal(body.agentResults.length, 2);
    assert.ok(body.agentResults.every(item => item.error));
    assert.equal(callCount, 2);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

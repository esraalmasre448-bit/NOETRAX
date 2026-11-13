import { initializeApp } from "firebase-admin/app";
import { getFirestore, FieldValue } from "firebase-admin/firestore";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { setGlobalOptions } from "firebase-functions/v2";

initializeApp();

const OWNER_UID = "ZZK2wGHUDmUXDcZlilVbEkeJj5v2";
const REGION = "europe-west1";

setGlobalOptions({
  region: REGION,
  maxInstances: 3,
  timeoutSeconds: 15,
  memory: "256MiB"
});

type OwnerRequest = {
  auth?: { uid: string; token?: Record<string, unknown> } | null;
  data?: unknown;
};

function requireOwner(request: OwnerRequest): string {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "يجب تسجيل الدخول أولاً.");
  }
  if (uid !== OWNER_UID) {
    throw new HttpsError("permission-denied", "هذا الخادم مخصص لحساب المالك.");
  }
  return uid;
}

export const getServerStatus = onCall(async (request) => {
  requireOwner(request as OwnerRequest);

  return {
    ok: true,
    service: "NOETRAX Central Server",
    version: "0.1.0",
    region: REGION,
    serverTime: new Date().toISOString(),
    integrations: {
      firebaseAdmin: true,
      aiAssistant: false,
      whatsappBusiness: false,
      sehati: false,
      shamCash: false
    }
  };
});

export const recordOwnerEvent = onCall(async (request) => {
  const uid = requireOwner(request as OwnerRequest);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const allowedEvents = new Set([
    "client_connected",
    "integration_opened",
    "diagnostic_requested"
  ]);
  const event = typeof data.event === "string" ? data.event : "";

  if (!allowedEvents.has(event)) {
    throw new HttpsError("invalid-argument", "نوع الحدث غير مسموح.");
  }

  const detail = typeof data.detail === "string" ? data.detail.slice(0, 240) : "";
  await getFirestore().collection("ownerAuditEvents").add({
    uid,
    event,
    detail,
    createdAt: FieldValue.serverTimestamp()
  });

  return { ok: true, recorded: true };
});

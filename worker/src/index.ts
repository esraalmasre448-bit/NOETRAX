import { createRemoteJWKSet, jwtVerify } from "jose";

interface Env {
  FIREBASE_PROJECT_ID: string;
  OWNER_UID: string;
}

const json = (data: unknown, status = 200): Response =>
  new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "x-content-type-options": "nosniff"
    }
  });

const firebaseKeys = createRemoteJWKSet(
  new URL("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com")
);

async function verifyOwner(request: Request, env: Env): Promise<boolean> {
  const authorization = request.headers.get("authorization") ?? "";
  const match = /^Bearer\s+(.+)$/i.exec(authorization);
  if (!match) return false;

  try {
    const { payload } = await jwtVerify(match[1], firebaseKeys, {
      issuer: `https://securetoken.google.com/${env.FIREBASE_PROJECT_ID}`,
      audience: env.FIREBASE_PROJECT_ID,
      algorithms: ["RS256"]
    });

    return typeof payload.sub === "string"
      && payload.sub.length > 0
      && payload.sub === env.OWNER_UID;
  } catch {
    return false;
  }
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);

    if (request.method === "GET" && url.pathname === "/health") {
      return json({
        ok: true,
        service: "NOETRAX Central Server",
        version: "0.1.0",
        serverTime: new Date().toISOString()
      });
    }

    if (request.method === "GET" && url.pathname === "/v1/status") {
      if (!(await verifyOwner(request, env))) {
        return json({ ok: false, error: "unauthorized" }, 401);
      }

      return json({
        ok: true,
        service: "NOETRAX Central Server",
        version: "0.1.0",
        serverTime: new Date().toISOString(),
        integrations: {
          firebaseAuth: true,
          aiAssistant: false,
          whatsappBusiness: false,
          sehati: false,
          shamCash: false
        }
      });
    }

    return json({ ok: false, error: "not_found" }, 404);
  }
};

/**
 * Camiguin Market media Worker.
 *
 * The phone never holds an R2 key or a Cloudinary secret. It sends its Firebase ID
 * token, this Worker checks the token, then writes the original photo to R2.
 * Cloudinary only builds sized copies from the R2 URL (see docs/media-workflow.md).
 *
 * Routes
 *   GET  /health
 *   POST /photos          body = image bytes, header Authorization: Bearer <idToken>
 *   POST /photos/delete   body = {"key": "originals/<uid>/xxx.jpg"}
 *   POST /crash           body = crash report text (auth optional)
 *   GET  /crash?key=...   returns the stored report text
 */

const MAX_BYTES = 10 * 1024 * 1024;
const JWKS_URL =
  "https://www.googleapis.com/robot/v1/metadata/jwk/securetoken@system.gserviceaccount.com";

self.camiguinJwksCache = { nextFetchAt: 0, keys: {} };

const CORS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "Authorization, Content-Type",
  "Access-Control-Allow-Methods": "POST, GET, OPTIONS",
  "Access-Control-Max-Age": "86400",
};

function json(body, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...CORS, "Content-Type": "application/json" },
  });
}

function base64UrlToBytes(value) {
  const padded = value.replace(/-/g, "+").replace(/_/g, "/");
  const binary = atob(padded + "=".repeat((4 - (padded.length % 4)) % 4));
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i += 1) bytes[i] = binary.charCodeAt(i);
  return bytes;
}

async function getJwk(kid) {
  const cache = self.camiguinJwksCache;
  if (Date.now() > cache.nextFetchAt || !cache.keys[kid]) {
    const response = await fetch(JWKS_URL);
    if (!response.ok) throw new Error("Could not load the Firebase signing keys.");
    const body = await response.json();
    const maxAge = Number((response.headers.get("Cache-Control") || "").match(/max-age=(\d+)/)?.[1] || 3600);
    const map = {};
    for (const k of body.keys || []) map[k.kid] = k;
    cache.keys = map;
    cache.nextFetchAt = Date.now() + maxAge * 1000;
  }
  const jwk = cache.keys[kid];
  if (!jwk) throw new Error("Unknown signing key.");
  return jwk;
}

async function verifyIdToken(idToken, projectId) {
  if (!idToken) throw new Error("Missing sign-in token.");
  const parts = idToken.split(".");
  if (parts.length !== 3) throw new Error("Malformed sign-in token.");
  const [headerB64, payloadB64, signatureB64] = parts;

  const header = JSON.parse(new TextDecoder().decode(base64UrlToBytes(headerB64)));
  const payload = JSON.parse(new TextDecoder().decode(base64UrlToBytes(payloadB64)));

  const jwk = await getJwk(header.kid);
  const key = await crypto.subtle.importKey(
    "jwk",
    jwk,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["verify"],
  );
  const valid = await crypto.subtle.verify(
    "RSASSA-PKCS1-v1_5",
    key,
    base64UrlToBytes(signatureB64),
    new TextEncoder().encode(`${headerB64}.${payloadB64}`),
  );
  if (!valid) throw new Error("Bad signature.");

  const now = Math.floor(Date.now() / 1000);
  if (Number(payload.exp) < now) throw new Error("Sign-in expired.");
  if (Number(payload.iat) > now + 60) throw new Error("Sign-in time is wrong.");
  if (payload.aud !== projectId) throw new Error("Wrong project.");
  if (payload.iss !== `https://securetoken.google.com/${projectId}`) throw new Error("Wrong issuer.");
  if (!payload.sub) throw new Error("No user id.");
  return payload;
}

function extensionFor(contentType) {
  const map = {
    "image/jpeg": "jpg",
    "image/png": "png",
    "image/webp": "webp",
    "image/heic": "heic",
  };
  return map[contentType] || "jpg";
}

function publicBase(env) {
  return (env.R2_PUBLIC_URL || "").replace(/\/$/, "");
}

async function handleUpload(request, env) {
  const auth = request.headers.get("Authorization") || "";
  const claims = await verifyIdToken(auth.replace(/^Bearer\s+/i, ""), env.FIREBASE_PROJECT_ID);

  const contentType = (request.headers.get("Content-Type") || "image/jpeg").split(";")[0];
  if (!contentType.startsWith("image/")) return json({ error: "Send an image." }, 415);

  const length = Number(request.headers.get("Content-Length") || 0);
  if (length > MAX_BYTES) return json({ error: "Photo is larger than 10 MB." }, 413);

  const bytes = await request.arrayBuffer();
  if (bytes.byteLength === 0) return json({ error: "Empty photo." }, 400);
  if (bytes.byteLength > MAX_BYTES) return json({ error: "Photo is larger than 10 MB." }, 413);

  const key = `originals/${claims.sub}/${crypto.randomUUID()}.${extensionFor(contentType)}`;
  await env.BUCKET.put(key, bytes, { httpMetadata: { contentType } });

  return json({ key, url: `${publicBase(env)}/${key}` });
}

async function handleDelete(request, env) {
  const auth = request.headers.get("Authorization") || "";
  const claims = await verifyIdToken(auth.replace(/^Bearer\s+/i, ""), env.FIREBASE_PROJECT_ID);

  let key = "";
  try {
    key = (await request.json()).key || "";
  } catch {
    return json({ error: "Send { key }." }, 400);
  }
  if (!key.startsWith(`originals/${claims.sub}/`)) return json({ error: "Not your photo." }, 403);

  await env.BUCKET.delete(key);
  return json({ key, deleted: true });
}

async function tryClaims(request, env) {
  const auth = request.headers.get("Authorization") || "";
  if (!auth) return null;
  try {
    return await verifyIdToken(auth.replace(/^Bearer\s+/i, ""), env.FIREBASE_PROJECT_ID);
  } catch {
    return null;
  }
}

async function handleCrash(request, env) {
  const text = await request.text();
  if (!text || text.length === 0) return json({ error: "Empty report." }, 400);
  if (text.length > 200_000) return json({ error: "Report too large." }, 413);

  const claims = await tryClaims(request, env);
  const uid = claims?.sub || "anon";
  const key = `crashes/${uid}/${Date.now()}-${crypto.randomUUID()}.txt`;
  await env.BUCKET.put(key, text, { httpMetadata: { contentType: "text/plain; charset=utf-8" } });

  const base = (env.R2_PUBLIC_URL || "").replace(/\/$/, "");
  return json({ key, url: `${base}/${key}` });
}

async function handleCrashGet(request, env) {
  const url = new URL(request.url);
  const key = url.searchParams.get("key") || "";
  if (!key.startsWith("crashes/")) return json({ error: "Not found." }, 404);
  const obj = await env.BUCKET.get(key);
  if (!obj) return json({ error: "Not found." }, 404);
  const text = await obj.text();
  return new Response(text, { status: 200, headers: { ...CORS, "Content-Type": "text/plain; charset=utf-8" } });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") return new Response(null, { headers: CORS });

    try {
      if (url.pathname === "/health") return json({ ok: true });
      if (url.pathname === "/photos" && request.method === "POST") return await handleUpload(request, env);
      if (url.pathname === "/photos/delete" && request.method === "POST") return await handleDelete(request, env);
      if (url.pathname === "/crash" && request.method === "POST") return await handleCrash(request, env);
      if (url.pathname === "/crash" && request.method === "GET") return await handleCrashGet(request, env);
      return json({ error: "Not found." }, 404);
    } catch (error) {
      return json({ error: error.message || "Request failed." }, 401);
    }
  },
};

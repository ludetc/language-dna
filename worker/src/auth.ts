import type { Env } from "./types.ts";

export const HEADER_APP_ID = "X-App-Id";
export const HEADER_TIMESTAMP = "X-Timestamp";
export const HEADER_SIGNATURE = "X-Signature";

const DEFAULT_ALLOWED_APP_ID = "com.ludet.language_dna";
const MAX_CLOCK_SKEW_SECONDS = 300; // 5 minutes replay window

export interface AuthResult {
  ok: boolean;
  status: number;
  error?: string;
}

export async function sha256Hex(data: string | Uint8Array): Promise<string> {
  const bytes = typeof data === "string" ? new TextEncoder().encode(data) : data;
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return bytesToHex(new Uint8Array(digest));
}

export function buildCanonicalString(
  method: string,
  pathname: string,
  timestamp: string,
  bodySha256Hex: string
): string {
  return `${method.toUpperCase()}\n${pathname}\n${timestamp}\n${bodySha256Hex}`;
}

export async function signRequest(params: {
  secret: string;
  method: string;
  pathname: string;
  timestamp: string;
  rawBody: string;
}): Promise<string> {
  const bodyHash = await sha256Hex(params.rawBody);
  const canonical = buildCanonicalString(
    params.method,
    params.pathname,
    params.timestamp,
    bodyHash
  );

  const key = await importHmacKey(params.secret, ["sign"]);
  const signature = await crypto.subtle.sign(
    "HMAC",
    key,
    new TextEncoder().encode(canonical)
  );
  return bytesToHex(new Uint8Array(signature));
}

export async function verifyAppRequest(
  request: Request,
  rawBody: string,
  env: Env,
  nowEpochSeconds: number = Math.floor(Date.now() / 1000)
): Promise<AuthResult> {
  const secret = env.APP_AUTH_SECRET?.trim();
  if (!secret) {
    return {
      ok: false,
      status: 500,
      error: "Server misconfiguration: APP_AUTH_SECRET is not set."
    };
  }

  // Reject cross-origin browser requests; only the native Android app should call this worker.
  if (request.headers.has("Origin")) {
    return {
      ok: false,
      status: 403,
      error: "Browser cross-origin requests are not allowed."
    };
  }

  const expectedAppId = (env.ALLOWED_APP_ID || DEFAULT_ALLOWED_APP_ID).trim();
  const appId = request.headers.get(HEADER_APP_ID)?.trim();
  if (!appId || appId !== expectedAppId) {
    return {
      ok: false,
      status: 403,
      error: "Invalid or missing app identifier."
    };
  }

  const timestampHeader = request.headers.get(HEADER_TIMESTAMP)?.trim();
  if (!timestampHeader || !/^\d{10}$/.test(timestampHeader)) {
    return {
      ok: false,
      status: 401,
      error: "Invalid or missing request timestamp."
    };
  }

  const timestampSec = Number(timestampHeader);
  if (Math.abs(nowEpochSeconds - timestampSec) > MAX_CLOCK_SKEW_SECONDS) {
    return {
      ok: false,
      status: 401,
      error: "Request timestamp expired. Check device clock."
    };
  }

  const signatureHex = request.headers.get(HEADER_SIGNATURE)?.trim().toLowerCase();
  if (!signatureHex || !/^[0-9a-f]{64}$/.test(signatureHex)) {
    return {
      ok: false,
      status: 401,
      error: "Invalid or missing request signature."
    };
  }

  const signatureBytes = hexToBytes(signatureHex);
  const url = new URL(request.url);
  const bodyHash = await sha256Hex(rawBody);
  const canonical = buildCanonicalString(
    request.method,
    url.pathname,
    timestampHeader,
    bodyHash
  );

  const key = await importHmacKey(secret, ["verify"]);
  const valid = await crypto.subtle.verify(
    "HMAC",
    key,
    signatureBytes,
    new TextEncoder().encode(canonical)
  );

  if (!valid) {
    return {
      ok: false,
      status: 401,
      error: "Unauthorized: signature verification failed."
    };
  }

  return { ok: true, status: 200 };
}

async function importHmacKey(
  secret: string,
  usages: ("sign" | "verify")[]
): Promise<CryptoKey> {
  return crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    usages
  );
}

function bytesToHex(bytes: Uint8Array): string {
  let out = "";
  for (let i = 0; i < bytes.length; i++) {
    out += bytes[i].toString(16).padStart(2, "0");
  }
  return out;
}

function hexToBytes(hex: string): Uint8Array {
  const out = new Uint8Array(hex.length / 2);
  for (let i = 0; i < out.length; i++) {
    out[i] = parseInt(hex.slice(i * 2, i * 2 + 2), 16);
  }
  return out;
}

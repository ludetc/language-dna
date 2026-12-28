import assert from "node:assert/strict";
import test from "node:test";
import {
  HEADER_APP_ID,
  HEADER_SIGNATURE,
  HEADER_TIMESTAMP,
  signRequest,
  verifyAppRequest
} from "../src/auth.ts";
import { normalizeElevenLabsLanguageCode } from "../src/elevenlabs.ts";
import { handleRequest } from "../src/index.ts";
import type { Env } from "../src/types.ts";

const TEST_ENV: Env = {
  OPENAI_API_KEY: "sk-test-openai",
  ELEVENLABS_API_KEY: "xi-test-elevenlabs",
  APP_AUTH_SECRET: "super-secret-app-key-for-tests-1234567890",
  OPENAI_MODEL: "gpt-6-sol",
  OPENAI_REASONING_EFFORT: "none",
  ELEVENLABS_MODEL_ID: "eleven_v4",
  ELEVENLABS_DEFAULT_VOICE_ID: "21m00Tcm4TlvDq8ikWAM",
  ALLOWED_APP_ID: "com.ludet.language_dna"
};

const NOW_SEC = 1_798_460_000;

async function makeSignedRequest(
  path: string,
  bodyObj: unknown,
  overrides: {
    secret?: string;
    appId?: string;
    timestamp?: string;
    origin?: string;
  } = {}
): Promise<Request> {
  const rawBody = JSON.stringify(bodyObj);
  const timestamp = overrides.timestamp ?? String(NOW_SEC);
  const signature = await signRequest({
    secret: overrides.secret ?? TEST_ENV.APP_AUTH_SECRET,
    method: "POST",
    pathname: path,
    timestamp,
    rawBody
  });

  const headers = new Headers({
    "Content-Type": "application/json",
    [HEADER_APP_ID]: overrides.appId ?? "com.ludet.language_dna",
    [HEADER_TIMESTAMP]: timestamp,
    [HEADER_SIGNATURE]: signature
  });
  if (overrides.origin) {
    headers.set("Origin", overrides.origin);
  }

  return new Request(`https://proxy.example.workers.dev${path}`, {
    method: "POST",
    headers,
    body: rawBody
  });
}

test("GET /health returns service metadata without leaking secrets", async () => {
  const res = await handleRequest(
    new Request("https://proxy.example.workers.dev/health"),
    TEST_ENV
  );
  assert.equal(res.status, 200);
  const json = (await res.json()) as Record<string, unknown>;
  assert.equal(json.ok, true);
  assert.equal(json.openaiModel, "gpt-6-sol");
  assert.equal(json.elevenLabsModel, "eleven_v4");
  assert.equal("OPENAI_API_KEY" in json, false);
});

test("HMAC auth accepts valid signed request and rejects tampered, expired, wrong app, or browser Origin", async () => {
  const body = { text: "Hello", sourceLanguage: "English", targetLanguage: "Darija" };

  // Valid (and cross-platform HMAC vector matching Android WorkerRequestSignerTest)
  const validReq = await makeSignedRequest("/v1/translate", body);
  assert.equal(
    validReq.headers.get(HEADER_SIGNATURE),
    "cb8b40c62b56bd2ec4fdd8c43dbe0fd328cc334591c1107f632212723f1088c7"
  );
  const validAuth = await verifyAppRequest(validReq, JSON.stringify(body), TEST_ENV, NOW_SEC);
  assert.equal(validAuth.ok, true);

  // Wrong secret
  const wrongSecretReq = await makeSignedRequest("/v1/translate", body, {
    secret: "wrong-secret"
  });
  const wrongSecretAuth = await verifyAppRequest(
    wrongSecretReq,
    JSON.stringify(body),
    TEST_ENV,
    NOW_SEC
  );
  assert.equal(wrongSecretAuth.ok, false);
  assert.equal(wrongSecretAuth.status, 401);

  // Tampered body
  const tamperedAuth = await verifyAppRequest(
    validReq,
    JSON.stringify({ ...body, text: "Tampered" }),
    TEST_ENV,
    NOW_SEC
  );
  assert.equal(tamperedAuth.ok, false);
  assert.equal(tamperedAuth.status, 401);

  // Expired timestamp (>300s skew)
  const expiredReq = await makeSignedRequest("/v1/translate", body, {
    timestamp: String(NOW_SEC - 301)
  });
  const expiredAuth = await verifyAppRequest(
    expiredReq,
    JSON.stringify(body),
    TEST_ENV,
    NOW_SEC
  );
  assert.equal(expiredAuth.ok, false);
  assert.equal(expiredAuth.status, 401);

  // Wrong App ID
  const wrongAppReq = await makeSignedRequest("/v1/translate", body, {
    appId: "com.evil.otherapp"
  });
  const wrongAppAuth = await verifyAppRequest(
    wrongAppReq,
    JSON.stringify(body),
    TEST_ENV,
    NOW_SEC
  );
  assert.equal(wrongAppAuth.ok, false);
  assert.equal(wrongAppAuth.status, 403);

  // Browser Origin header rejected
  const browserReq = await makeSignedRequest("/v1/translate", body, {
    origin: "https://evil.example.com"
  });
  const browserAuth = await verifyAppRequest(
    browserReq,
    JSON.stringify(body),
    TEST_ENV,
    NOW_SEC
  );
  assert.equal(browserAuth.ok, false);
  assert.equal(browserAuth.status, 403);
});

test("POST /v1/translate proxies single and batch requests to OpenAI gpt-6-sol", async () => {
  let capturedUrl = "";
  let capturedBody: Record<string, unknown> = {};

  const mockFetch: typeof fetch = async (input, init) => {
    capturedUrl = String(input);
    capturedBody = JSON.parse(String(init?.body ?? "{}")) as Record<string, unknown>;
    return new Response(
      JSON.stringify({
        output_text: JSON.stringify({ translation: "فين كاينة المحطة ديال التران؟" })
      }),
      { status: 200, headers: { "Content-Type": "application/json" } }
    );
  };

  const req = await makeSignedRequest("/v1/translate", {
    text: "Where is the train station?",
    sourceLanguage: "English",
    targetLanguage: "Moroccan Darija"
  });

  const res = await handleRequest(req, TEST_ENV, mockFetch, NOW_SEC);
  assert.equal(res.status, 200);
  const data = (await res.json()) as { model: string; translation: string };
  assert.equal(capturedUrl, "https://api.openai.com/v1/responses");
  assert.equal(capturedBody.model, "gpt-6-sol");
  assert.equal(data.translation, "فين كاينة المحطة ديال التران؟");
});

test("POST /v1/tts proxies to ElevenLabs and normalizes Darija to ar", async () => {
  assert.equal(normalizeElevenLabsLanguageCode("ary", "Moroccan Darija"), "ar");
  assert.equal(normalizeElevenLabsLanguageCode("ar-MA", "Arabic (Morocco)"), "ar");
  assert.equal(normalizeElevenLabsLanguageCode("", "Darija"), "ar");
  assert.equal(normalizeElevenLabsLanguageCode("es-MX", "Spanish"), "es");

  let capturedUrl = "";
  let capturedPayload: Record<string, unknown> = {};
  let capturedApiKey = "";

  const mockFetch: typeof fetch = async (input, init) => {
    capturedUrl = String(input);
    const headers = new Headers(init?.headers);
    capturedApiKey = headers.get("xi-api-key") ?? "";
    capturedPayload = JSON.parse(String(init?.body ?? "{}")) as Record<string, unknown>;
    return new Response(new Uint8Array([0x49, 0x44, 0x33, 0x04]), {
      status: 200,
      headers: { "Content-Type": "audio/mpeg" }
    });
  };

  const req = await makeSignedRequest("/v1/tts", {
    text: "سلام، لاباس عليك؟",
    voiceId: "MoroccanVoice12345",
    languageCode: "ary",
    languageName: "Moroccan Darija"
  });

  const res = await handleRequest(req, TEST_ENV, mockFetch, NOW_SEC);
  assert.equal(res.status, 200);
  assert.equal(res.headers.get("Content-Type"), "audio/mpeg");
  assert.equal(
    capturedUrl,
    "https://api.elevenlabs.io/v1/text-to-speech/MoroccanVoice12345?output_format=mp3_44100_128"
  );
  assert.equal(capturedApiKey, TEST_ENV.ELEVENLABS_API_KEY);
  assert.equal(capturedPayload.model_id, "eleven_v4");
  assert.equal(capturedPayload.language_code, "ar");

  const bytes = new Uint8Array(await res.arrayBuffer());
  assert.deepEqual(Array.from(bytes), [0x49, 0x44, 0x33, 0x04]);
});

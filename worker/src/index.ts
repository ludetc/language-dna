import { verifyAppRequest } from "./auth.ts";
import { handleTts } from "./elevenlabs.ts";
import { handleTranslate, HttpError } from "./openai.ts";
import type { Env, TranslateRequest, TtsRequest } from "./types.ts";

const MAX_BODY_BYTES = 64 * 1024; // 64 KB

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    return handleRequest(request, env);
  }
};

export async function handleRequest(
  request: Request,
  env: Env,
  fetchImpl: typeof fetch = fetch,
  nowEpochSeconds?: number
): Promise<Response> {
  const url = new URL(request.url);
  const path = url.pathname;

  if (request.method === "GET" && path === "/health") {
    return jsonResponse(200, {
      ok: true,
      service: "languagedna-ai-proxy",
      openaiModel: env.OPENAI_MODEL || "gpt-6-sol",
      elevenLabsModel: env.ELEVENLABS_MODEL_ID || "eleven_v4"
    });
  }

  if (request.method !== "POST") {
    return jsonResponse(405, { error: "Method not allowed." });
  }

  if (path !== "/v1/translate" && path !== "/v1/tts") {
    return jsonResponse(404, { error: "Not found." });
  }

  let rawBody: string;
  try {
    rawBody = await request.text();
  } catch {
    return jsonResponse(400, { error: "Unable to read request body." });
  }

  if (new TextEncoder().encode(rawBody).byteLength > MAX_BODY_BYTES) {
    return jsonResponse(413, { error: "Request body too large." });
  }

  const auth = await verifyAppRequest(request, rawBody, env, nowEpochSeconds);
  if (!auth.ok) {
    return jsonResponse(auth.status, { error: auth.error || "Unauthorized." });
  }

  let parsedBody: unknown;
  try {
    parsedBody = JSON.parse(rawBody);
  } catch {
    return jsonResponse(400, { error: "Request body must be valid JSON." });
  }

  if (!parsedBody || typeof parsedBody !== "object") {
    return jsonResponse(400, { error: "Request body must be a JSON object." });
  }

  try {
    if (path === "/v1/translate") {
      const result = await handleTranslate(
        parsedBody as TranslateRequest,
        env,
        fetchImpl
      );
      return jsonResponse(200, result);
    }

    return await handleTts(parsedBody as TtsRequest, env, fetchImpl);
  } catch (err) {
    if (err instanceof HttpError) {
      return jsonResponse(err.status, { error: err.message });
    }
    const message = err instanceof Error ? err.message : "Internal server error.";
    return jsonResponse(500, { error: message });
  }
}

function jsonResponse(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff"
    }
  });
}

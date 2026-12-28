import { HttpError } from "./openai.ts";
import type { Env, TtsRequest } from "./types.ts";

const ELEVENLABS_BASE_URL = "https://api.elevenlabs.io/v1/text-to-speech";
const DEFAULT_ELEVENLABS_MODEL = "eleven_v4";
const MAX_TTS_CHARS = 2000;
const VOICE_ID_PATTERN = /^[A-Za-z0-9_-]{8,64}$/;
const MODEL_ID_PATTERN = /^[A-Za-z0-9._-]{3,64}$/;

/**
 * Normalizes a language code or name to the ISO 639-1 code expected by ElevenLabs.
 * Moroccan Darija ("ary", "ar-MA", "darija", "moroccan") maps to "ar" since ElevenLabs
 * routes Arabic regional dialects through "ar" + the dialect text/voice profile.
 */
export function normalizeElevenLabsLanguageCode(
  languageCode?: string,
  languageName?: string
): string | undefined {
  const combined = `${languageCode ?? ""} ${languageName ?? ""}`.trim().toLowerCase();
  if (!combined) return undefined;

  if (
    /\b(darija|moroccan|ary|arz|ar[-_][a-z]{2})\b/.test(combined) ||
    combined === "ar"
  ) {
    return "ar";
  }

  const rawCode = (languageCode ?? "").trim().toLowerCase();
  if (!rawCode) return undefined;

  // Strip regional subtags (e.g. es-MX -> es, pt-BR -> pt)
  const primary = rawCode.split(/[-_]/)[0];
  if (/^[a-z]{2}$/.test(primary)) {
    return primary;
  }

  return undefined;
}

export async function handleTts(
  body: TtsRequest,
  env: Env,
  fetchImpl: typeof fetch = fetch
): Promise<Response> {
  const apiKey = env.ELEVENLABS_API_KEY?.trim();
  if (!apiKey) {
    throw new HttpError(500, "Server misconfiguration: ELEVENLABS_API_KEY is not set.");
  }

  const text = typeof body.text === "string" ? body.text.trim() : "";
  if (!text || text.length > MAX_TTS_CHARS) {
    throw new HttpError(
      400,
      `text is required and must be at most ${MAX_TTS_CHARS} characters.`
    );
  }

  const voiceId = (body.voiceId || env.ELEVENLABS_DEFAULT_VOICE_ID || "").trim();
  if (!voiceId || !VOICE_ID_PATTERN.test(voiceId)) {
    throw new HttpError(400, "Invalid or missing ElevenLabs voiceId.");
  }

  const modelId = (body.modelId || env.ELEVENLABS_MODEL_ID || DEFAULT_ELEVENLABS_MODEL).trim();
  if (!MODEL_ID_PATTERN.test(modelId)) {
    throw new HttpError(400, "Invalid ElevenLabs modelId.");
  }

  const languageCode = normalizeElevenLabsLanguageCode(
    body.languageCode,
    body.languageName
  );

  const payload: Record<string, unknown> = {
    text,
    model_id: modelId
  };

  if (languageCode) {
    payload.language_code = languageCode;
  }

  if (
    typeof body.stability === "number" ||
    typeof body.similarityBoost === "number"
  ) {
    payload.voice_settings = {
      ...(typeof body.stability === "number" ? { stability: body.stability } : {}),
      ...(typeof body.similarityBoost === "number"
        ? { similarity_boost: body.similarityBoost }
        : {})
    };
  }

  const upstreamUrl = `${ELEVENLABS_BASE_URL}/${encodeURIComponent(voiceId)}?output_format=mp3_44100_128`;
  const upstream = await fetchImpl(upstreamUrl, {
    method: "POST",
    headers: {
      "xi-api-key": apiKey,
      "Content-Type": "application/json",
      Accept: "audio/mpeg"
    },
    body: JSON.stringify(payload)
  });

  if (!upstream.ok) {
    const errText = await upstream.text();
    let detail = errText.slice(0, 250);
    try {
      const parsed = JSON.parse(errText) as {
        detail?: string | { message?: string };
      };
      if (typeof parsed.detail === "string") {
        detail = parsed.detail;
      } else if (parsed.detail?.message) {
        detail = parsed.detail.message;
      }
    } catch {
      // Keep raw snippet
    }
    throw new HttpError(
      upstream.status >= 400 && upstream.status < 500 ? 502 : 503,
      `ElevenLabs request failed (${upstream.status}): ${detail || "TTS error"}`
    );
  }

  const headers = new Headers();
  headers.set("Content-Type", upstream.headers.get("Content-Type") || "audio/mpeg");
  headers.set("Cache-Control", "no-store");
  headers.set("X-Content-Type-Options", "nosniff");
  headers.set("X-ElevenLabs-Model", modelId);

  return new Response(upstream.body, {
    status: 200,
    headers
  });
}

import type { Env, TranslateRequest } from "./types.ts";

const OPENAI_RESPONSES_URL = "https://api.openai.com/v1/responses";
const DEFAULT_OPENAI_MODEL = "gpt-6-sol";
const MAX_BATCH_SIZE = 50;
const MAX_SINGLE_TEXT_CHARS = 1000;

export interface TranslateResult {
  model: string;
  translation?: string;
  translations?: string[];
}

interface OpenAiResponsePayload {
  output_text?: string;
  output?: Array<{
    type?: string;
    content?: Array<{
      type?: string;
      text?: string;
    }>;
  }>;
  error?: {
    message?: string;
  };
}

export async function handleTranslate(
  body: TranslateRequest,
  env: Env,
  fetchImpl: typeof fetch = fetch
): Promise<TranslateResult> {
  const apiKey = env.OPENAI_API_KEY?.trim();
  if (!apiKey) {
    throw new HttpError(500, "Server misconfiguration: OPENAI_API_KEY is not set.");
  }

  const sourceLanguage = body.sourceLanguage?.trim();
  const targetLanguage = body.targetLanguage?.trim();
  if (!sourceLanguage || !targetLanguage) {
    throw new HttpError(400, "Both sourceLanguage and targetLanguage are required.");
  }

  const model = (env.OPENAI_MODEL || DEFAULT_OPENAI_MODEL).trim();
  const reasoningEffort = (env.OPENAI_REASONING_EFFORT || "none").trim();
  const extraNotes = body.notes?.trim();

  const isBatch = "texts" in body && Array.isArray(body.texts);

  if (isBatch) {
    const cleaned = body.texts.map((t) => (typeof t === "string" ? t.trim() : ""));
    if (cleaned.length === 0 || cleaned.length > MAX_BATCH_SIZE) {
      throw new HttpError(
        400,
        `texts must contain between 1 and ${MAX_BATCH_SIZE} sentences.`
      );
    }
    if (cleaned.some((t) => !t || t.length > MAX_SINGLE_TEXT_CHARS)) {
      throw new HttpError(
        400,
        `Each sentence must be non-empty and at most ${MAX_SINGLE_TEXT_CHARS} characters.`
      );
    }

    const parsed = await callOpenAiStructured<{ translations: string[] }>(
      {
        apiKey,
        model,
        reasoningEffort,
        instructions: buildSystemPrompt(sourceLanguage, targetLanguage, extraNotes),
        input: JSON.stringify({
          task: "Translate each sentence in order. Return an array with the exact same length and order.",
          sourceLanguage,
          targetLanguage,
          sentences: cleaned
        }),
        schemaName: "batch_translation",
        schema: {
          type: "object",
          additionalProperties: false,
          required: ["translations"],
          properties: {
            translations: {
              type: "array",
              items: { type: "string" }
            }
          }
        }
      },
      fetchImpl
    );

    if (
      !Array.isArray(parsed.translations) ||
      parsed.translations.length !== cleaned.length
    ) {
      throw new HttpError(
        502,
        "Translation provider returned an unexpected number of sentences."
      );
    }

    return {
      model,
      translations: parsed.translations.map((t) => t.trim())
    };
  }

  const text = "text" in body && typeof body.text === "string" ? body.text.trim() : "";
  if (!text || text.length > MAX_SINGLE_TEXT_CHARS) {
    throw new HttpError(
      400,
      `text is required and must be at most ${MAX_SINGLE_TEXT_CHARS} characters.`
    );
  }

  const parsed = await callOpenAiStructured<{ translation: string }>(
    {
      apiKey,
      model,
      reasoningEffort,
      instructions: buildSystemPrompt(sourceLanguage, targetLanguage, extraNotes),
      input: `Translate from ${sourceLanguage} to ${targetLanguage}:\n${text}`,
      schemaName: "single_translation",
      schema: {
        type: "object",
        additionalProperties: false,
        required: ["translation"],
        properties: {
          translation: { type: "string" }
        }
      }
    },
    fetchImpl
  );

  if (typeof parsed.translation !== "string" || !parsed.translation.trim()) {
    throw new HttpError(502, "Translation provider returned an empty translation.");
  }

  return {
    model,
    translation: parsed.translation.trim()
  };
}

function buildSystemPrompt(
  sourceLanguage: string,
  targetLanguage: string,
  extraNotes?: string
): string {
  const isDarija = /darija|moroccan/i.test(targetLanguage);
  const dialectGuidance = isDarija
    ? " For Moroccan Darija, use natural everyday spoken Moroccan Arabic written in Arabic script (not formal Modern Standard Arabic, and not Latin/Arabizi unless explicitly requested) so it sounds natural when spoken aloud."
    : "";

  const notesClause = extraNotes ? ` Additional guidance: ${extraNotes}` : "";

  return (
    `You are a precise translator for a language-learning flashcard app. ` +
    `Translate natural everyday sentences from ${sourceLanguage} into ${targetLanguage}. ` +
    `Use natural, idiomatic spoken phrasing suitable for daily conversation. ` +
    `Do not include explanations, romanization, or alternatives—only the translation itself.` +
    dialectGuidance +
    notesClause
  );
}

async function callOpenAiStructured<T>(
  params: {
    apiKey: string;
    model: string;
    reasoningEffort: string;
    instructions: string;
    input: string;
    schemaName: string;
    schema: Record<string, unknown>;
  },
  fetchImpl: typeof fetch
): Promise<T> {
  const payload: Record<string, unknown> = {
    model: params.model,
    instructions: params.instructions,
    input: params.input,
    text: {
      format: {
        type: "json_schema",
        name: params.schemaName,
        strict: true,
        schema: params.schema
      }
    }
  };

  if (params.reasoningEffort) {
    payload.reasoning = { effort: params.reasoningEffort };
  }

  const response = await fetchImpl(OPENAI_RESPONSES_URL, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${params.apiKey}`,
      "Content-Type": "application/json"
    },
    body: JSON.stringify(payload)
  });

  const rawText = await response.text();
  let json: OpenAiResponsePayload | null = null;
  try {
    json = JSON.parse(rawText) as OpenAiResponsePayload;
  } catch {
    // Non-JSON upstream error
  }

  if (!response.ok) {
    const upstreamMsg = json?.error?.message || rawText.slice(0, 200) || "OpenAI error";
    throw new HttpError(
      response.status >= 400 && response.status < 500 ? 502 : 503,
      `OpenAI request failed (${response.status}): ${upstreamMsg}`
    );
  }

  const outputText = extractOutputText(json);
  if (!outputText) {
    throw new HttpError(502, "OpenAI returned no text output.");
  }

  try {
    return JSON.parse(outputText) as T;
  } catch {
    throw new HttpError(502, "Failed to parse structured JSON from OpenAI.");
  }
}

function extractOutputText(payload: OpenAiResponsePayload | null): string | null {
  if (!payload) return null;
  if (typeof payload.output_text === "string" && payload.output_text.trim()) {
    return payload.output_text;
  }
  if (Array.isArray(payload.output)) {
    for (const item of payload.output) {
      if (!Array.isArray(item.content)) continue;
      for (const part of item.content) {
        if (typeof part.text === "string" && part.text.trim()) {
          return part.text;
        }
      }
    }
  }
  return null;
}

export class HttpError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

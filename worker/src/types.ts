export interface Env {
  // Secrets (set via `wrangler secret put` or `.dev.vars`)
  OPENAI_API_KEY: string;
  ELEVENLABS_API_KEY: string;
  APP_AUTH_SECRET: string;

  // Non-secret config vars (from wrangler.toml)
  OPENAI_MODEL?: string;
  OPENAI_REASONING_EFFORT?: string;
  ELEVENLABS_MODEL_ID?: string;
  ELEVENLABS_DEFAULT_VOICE_ID?: string;
  ALLOWED_APP_ID?: string;
}

export interface SingleTranslateRequest {
  text: string;
  sourceLanguage: string;
  targetLanguage: string;
  notes?: string;
}

export interface BatchTranslateRequest {
  texts: string[];
  sourceLanguage: string;
  targetLanguage: string;
  notes?: string;
}

export type TranslateRequest = SingleTranslateRequest | BatchTranslateRequest;

export interface TtsRequest {
  text: string;
  voiceId?: string;
  modelId?: string;
  languageCode?: string;
  languageName?: string;
  stability?: number;
  similarityBoost?: number;
}

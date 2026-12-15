import { readField, readFirst, requireSuccess } from './source';

const MODELS_URL = 'https://generativelanguage.googleapis.com/v1beta/models';
const REQUEST_TIMEOUT_MILLISECONDS = 12_000;

export type GeminiSettings = {
  readonly GEMINI_API_KEY: string;
  readonly GEMINI_MODEL: string;
};

export async function generateText(prompt: string, settings: GeminiSettings): Promise<string> {
  const response = await fetch(`${MODELS_URL}/${settings.GEMINI_MODEL}:generateContent`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'x-goog-api-key': settings.GEMINI_API_KEY },
    body: JSON.stringify({ contents: [{ role: 'user', parts: [{ text: prompt }] }] }),
    signal: AbortSignal.timeout(REQUEST_TIMEOUT_MILLISECONDS),
  });
  return readAnswer(await requireSuccess(response).json());
}

function readAnswer(body: unknown): string {
  const parts = readField(readField(readFirst(readField(body, 'candidates')), 'content'), 'parts');
  if (!Array.isArray(parts)) return '';

  return parts
    .filter((part) => readField(part, 'thought') !== true)
    .map((part) => readField(part, 'text'))
    .filter((text) => typeof text === 'string')
    .join('')
    .trim();
}

import { describeFacts } from './facts';
import { generateText, type GeminiSettings } from './gemini';
import { loadNotes } from './notes';
import { findMoveIdea, findOpening, type Opening } from './openings';
import { parsePosition, type Position } from './position';
import { findPositionData } from './positionData';
import { buildFactsPrompt, buildMovePrompt, buildMovesOnlyPrompt, buildOpeningPrompt } from './prompt';
import type { KeyValueStore } from './store';

const CACHE_PREFIX = 'explanation:v4:';
const USAGE_PREFIX = 'usage:v1:';
const SECONDS_PER_DAY = 24 * 60 * 60;
const FULL_SOURCES_CACHE_SECONDS = 180 * SECONDS_PER_DAY;
const PARTIAL_SOURCES_CACHE_SECONDS = SECONDS_PER_DAY;
const USAGE_SECONDS = 2 * SECONDS_PER_DAY;
const DAILY_LIMIT = 60;
const MAX_ATTEMPTS = 2;
const PIECE_MOVE_PATTERN = /\b(?:O-O-O|O-O|[KQRBN][a-h]?[1-8]?x?[a-h][1-8]|[a-h]x[a-h][1-8])/g;

const Scope = { Move: 'move', Opening: 'opening' } as const;
type Scope = (typeof Scope)[keyof typeof Scope];

export const Mode = { Mixed: 'mixed', Moves: 'moves', Facts: 'facts' } as const;
export type Mode = (typeof Mode)[keyof typeof Mode];

export type ExplanationRequest = {
  readonly openingId: string;
  readonly opening: Opening;
  readonly scope: Scope;
  readonly mode: Mode;
  readonly position: Position;
};

export type ExplanationEnv = GeminiSettings & { readonly NOTES: KeyValueStore };

export type ExplanationResult =
  | { readonly kind: 'explained'; readonly text: string }
  | { readonly kind: 'dailyLimitReached' }
  | { readonly kind: 'unavailable' };

type Prompt = { readonly text: string; readonly cacheSeconds: number; readonly hasSources: boolean };

export function parseExplanationRequest(searchParams: URLSearchParams): ExplanationRequest | undefined {
  const openingId = searchParams.get('opening') ?? '';
  const opening = findOpening(openingId);
  const scope = Object.values(Scope).find((value) => value === searchParams.get('scope'));
  const mode = Object.values(Mode).find((value) => value === (searchParams.get('mode') ?? Mode.Mixed));
  const position = parsePosition(searchParams.get('moves'));
  if (!opening || !scope || !mode || !position || findMoveIdea(position.moves) === undefined) return undefined;
  if (scope === Scope.Opening && mode !== Mode.Mixed) return undefined;

  return { openingId, opening, scope, mode, position };
}

export async function loadExplanation(
  request: ExplanationRequest,
  { env, userId }: { readonly env: ExplanationEnv; readonly userId: string },
): Promise<ExplanationResult> {
  const cacheKey = buildCacheKey(request);
  const cached = await env.NOTES.get(cacheKey);
  if (cached !== null) return { kind: 'explained', text: cached };
  if (!(await reserveGeneration(userId, env.NOTES))) return { kind: 'dailyLimitReached' };

  const prompt = await buildPrompt(request, env.NOTES);
  const text = await generateCheckedText(prompt, env);
  if (text === undefined) return { kind: 'unavailable' };

  await env.NOTES.put(cacheKey, text, { expirationTtl: prompt.cacheSeconds });
  return { kind: 'explained', text };
}

function buildCacheKey({ openingId, scope, mode, position }: ExplanationRequest): string {
  const modePrefix = mode === Mode.Mixed ? '' : `${mode}:`;
  return `${CACHE_PREFIX}${modePrefix}${openingId}:${scope}:${position.moves.join(' ')}`;
}

async function reserveGeneration(userId: string, store: KeyValueStore): Promise<boolean> {
  const today = new Date().toISOString().slice(0, 10);
  const usageKey = `${USAGE_PREFIX}${userId}:${today}`;
  const usedToday = Number((await store.get(usageKey)) ?? 0);
  if (usedToday >= DAILY_LIMIT) return false;

  await store.put(usageKey, String(usedToday + 1), { expirationTtl: USAGE_SECONDS });
  return true;
}

async function buildPrompt(
  { opening, scope, mode, position }: ExplanationRequest,
  store: KeyValueStore,
): Promise<Prompt> {
  if (mode === Mode.Moves) {
    return { text: buildMovesOnlyPrompt(position), cacheSeconds: FULL_SOURCES_CACHE_SECONDS, hasSources: false };
  }
  if (mode === Mode.Facts) {
    return { text: buildFactsPrompt(position, gatherFacts(position)), cacheSeconds: FULL_SOURCES_CACHE_SECONDS, hasSources: true };
  }
  if (scope === Scope.Opening) {
    return { text: buildOpeningPrompt(opening, position), cacheSeconds: FULL_SOURCES_CACHE_SECONDS, hasSources: true };
  }
  const notes = await loadNotes(position, store);
  return {
    text: buildMovePrompt({ opening, position, evaluation: notes?.evaluation }),
    cacheSeconds: notes?.isComplete ? FULL_SOURCES_CACHE_SECONDS : PARTIAL_SOURCES_CACHE_SECONDS,
    hasSources: true,
  };
}

export function gatherFacts({ moves }: Position): ReadonlyArray<string> {
  return describeFacts(moves, { before: findPositionData(moves.slice(0, -1)), after: findPositionData(moves) });
}

async function generateCheckedText(prompt: Prompt, settings: GeminiSettings): Promise<string | undefined> {
  for (let attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
    try {
      const text = await generateText(prompt.text, settings);
      const inventedMoves = prompt.hasSources ? findInventedMoves(text, prompt.text) : [];
      if (text !== '' && inventedMoves.length === 0) return text;
      console.warn('Answer rejected', inventedMoves.join(' ') || 'empty');
    } catch (error: unknown) {
      console.warn('Gemini failed', error instanceof Error ? error.message : 'unknown error');
    }
  }
  return undefined;
}

function findInventedMoves(text: string, prompt: string): ReadonlyArray<string> {
  const knownMoves = new Set(prompt.match(PIECE_MOVE_PATTERN));
  return (text.match(PIECE_MOVE_PATTERN) ?? []).filter((move) => !knownMoves.has(move));
}

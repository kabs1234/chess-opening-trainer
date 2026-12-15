import { findUserId } from './account';
import { loadExplanation, parseExplanationRequest, type ExplanationEnv, type ExplanationResult } from './explanations';
import { loadNotes } from './notes';
import { parsePosition } from './position';

const NOTES_PATH = '/v1/notes';
const EXPLANATIONS_PATH = '/v1/explanations';
const UNKNOWN_CLIENT = 'unknown';

type RateLimiter = { limit(options: { key: string }): Promise<{ success: boolean }> };

export type Env = ExplanationEnv & {
  readonly NOTES_LIMITER: RateLimiter;
  readonly AI_LIMITER: RateLimiter;
  readonly FIREBASE_PROJECT_ID: string;
};

type ApiError = {
  readonly status: number;
  readonly code: string;
  readonly message: string;
};

const Errors = {
  NotFound: { status: 404, code: 'NOT_FOUND', message: 'No such address.' },
  InvalidMoves: {
    status: 400,
    code: 'INVALID_MOVES',
    message: 'Send 1 to 30 legal moves in standard notation, separated by commas.',
  },
  InvalidExplanationRequest: {
    status: 400,
    code: 'INVALID_REQUEST',
    message: 'Send a supported opening, its moves and the scope "move" or "opening".',
  },
  SignInRequired: { status: 401, code: 'SIGN_IN_REQUIRED', message: 'Sign in to use AI explanations.' },
  TooManyRequests: {
    status: 429,
    code: 'TOO_MANY_REQUESTS',
    message: 'Too many requests. Try again in a minute.',
  },
  DailyLimitReached: {
    status: 429,
    code: 'DAILY_LIMIT_REACHED',
    message: 'You have used all new AI explanations for today.',
  },
  SourcesUnavailable: { status: 502, code: 'SOURCES_UNAVAILABLE', message: 'Wikibooks and Lichess did not answer.' },
  AiUnavailable: { status: 503, code: 'AI_UNAVAILABLE', message: 'The AI did not give a usable answer.' },
} as const satisfies Record<string, ApiError>;

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const { pathname } = new URL(request.url);
    if (request.method !== 'GET') return createErrorResponse(Errors.NotFound);

    switch (pathname) {
      case NOTES_PATH:
        return respondWithNotes(request, env);
      case EXPLANATIONS_PATH:
        return respondWithExplanation(request, env);
      default:
        return createErrorResponse(Errors.NotFound);
    }
  },
};

async function respondWithNotes(request: Request, env: Env): Promise<Response> {
  if (!(await isClientWithinLimit(request, env))) return createErrorResponse(Errors.TooManyRequests);

  const position = parsePosition(new URL(request.url).searchParams.get('moves'));
  if (position === undefined) return createErrorResponse(Errors.InvalidMoves);

  const notes = await loadNotes(position, env.NOTES);
  return notes === undefined ? createErrorResponse(Errors.SourcesUnavailable) : Response.json(notes);
}

async function respondWithExplanation(request: Request, env: Env): Promise<Response> {
  if (!(await isClientWithinLimit(request, env))) return createErrorResponse(Errors.TooManyRequests);

  const userId = await findUserId(request, env.FIREBASE_PROJECT_ID);
  if (userId === undefined) return createErrorResponse(Errors.SignInRequired);

  const { success: isUserWithinLimit } = await env.AI_LIMITER.limit({ key: userId });
  if (!isUserWithinLimit) return createErrorResponse(Errors.TooManyRequests);

  const explanationRequest = parseExplanationRequest(new URL(request.url).searchParams);
  if (explanationRequest === undefined) return createErrorResponse(Errors.InvalidExplanationRequest);

  return createExplanationResponse(await loadExplanation(explanationRequest, { env, userId }));
}

async function isClientWithinLimit(request: Request, env: Env): Promise<boolean> {
  const client = request.headers.get('CF-Connecting-IP') ?? UNKNOWN_CLIENT;
  const { success } = await env.NOTES_LIMITER.limit({ key: client });
  return success;
}

function createExplanationResponse(result: ExplanationResult): Response {
  switch (result.kind) {
    case 'explained':
      return Response.json({ text: result.text });
    case 'dailyLimitReached':
      return createErrorResponse(Errors.DailyLimitReached);
    case 'unavailable':
      return createErrorResponse(Errors.AiUnavailable);
  }
}

function createErrorResponse({ status, code, message }: ApiError): Response {
  return Response.json({ code, message }, { status });
}

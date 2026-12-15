import { loadNotesJson, type NotesStore } from './notes';
import { parsePosition } from './position';

const NOTES_PATH = '/v1/notes';
const UNKNOWN_CLIENT = 'unknown';

const HttpStatus = {
  BadRequest: 400,
  NotFound: 404,
  TooManyRequests: 429,
  BadGateway: 502,
} as const;

export type Env = {
  readonly NOTES: NotesStore;
  readonly NOTES_LIMITER: { limit(options: { key: string }): Promise<{ success: boolean }> };
};

type ApiError = {
  readonly status: number;
  readonly code: string;
  readonly message: string;
};

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const { pathname, searchParams } = new URL(request.url);
    if (request.method !== 'GET' || pathname !== NOTES_PATH) {
      return createErrorResponse({ status: HttpStatus.NotFound, code: 'NOT_FOUND', message: 'No such address.' });
    }
    if (!(await isWithinLimit(request, env))) {
      return createErrorResponse({
        status: HttpStatus.TooManyRequests,
        code: 'TOO_MANY_REQUESTS',
        message: 'Too many requests. Try again in a minute.',
      });
    }
    return respondWithNotes(searchParams.get('moves'), env);
  },
};

async function isWithinLimit(request: Request, env: Env): Promise<boolean> {
  const client = request.headers.get('CF-Connecting-IP') ?? UNKNOWN_CLIENT;
  const { success } = await env.NOTES_LIMITER.limit({ key: client });
  return success;
}

async function respondWithNotes(movesParam: string | null, env: Env): Promise<Response> {
  const position = parsePosition(movesParam);
  if (position === undefined) {
    return createErrorResponse({
      status: HttpStatus.BadRequest,
      code: 'INVALID_MOVES',
      message: 'Send 1 to 30 legal moves in standard notation, separated by commas.',
    });
  }

  const notesJson = await loadNotesJson(position, env.NOTES);
  if (notesJson === undefined) {
    return createErrorResponse({
      status: HttpStatus.BadGateway,
      code: 'SOURCES_UNAVAILABLE',
      message: 'Wikibooks and Lichess did not answer.',
    });
  }
  return new Response(notesJson, { headers: { 'Content-Type': 'application/json; charset=utf-8' } });
}

function createErrorResponse({ status, code, message }: ApiError): Response {
  return Response.json({ code, message }, { status });
}

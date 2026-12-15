import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import worker, { type Env } from '../src/index';
import { createEnv, PAGE_TEXT, PAGE_URL, stubUpstreams, workingUpstreams } from './fixtures';

function requestNotes(env: Env, query = 'moves=e4,e5,Nf3,Nc6,Bc4'): Promise<Response> {
  return worker.fetch(new Request(`https://server.test/v1/notes?${query}`), env);
}

describe('GET /v1/notes', () => {
  beforeEach(() => void stubUpstreams(workingUpstreams));
  afterEach(() => void vi.unstubAllGlobals());

  it('combines the Wikibooks text with the Stockfish score', async () => {
    const response = await requestNotes(createEnv());

    expect(response.status).toBe(200);
    expect(await response.json()).toEqual({
      note: { text: PAGE_TEXT, sourceUrl: PAGE_URL },
      evaluation: { centipawns: 7, depth: 55 },
      isComplete: true,
    });
  });

  it('answers a repeated request without asking the sources again', async () => {
    const fetchStub = stubUpstreams(workingUpstreams);
    const env = createEnv();

    await requestNotes(env);
    await requestNotes(env);

    expect(fetchStub).toHaveBeenCalledTimes(2);
  });

  it('returns nulls when neither source knows the position', async () => {
    stubUpstreams({
      ...workingUpstreams,
      wikibooks: () => Response.json({ query: { pages: [{ missing: true }] } }),
      lichess: () => new Response(null, { status: 404 }),
    });

    const response = await requestNotes(createEnv());

    expect(await response.json()).toEqual({ note: null, evaluation: null, isComplete: true });
  });

  it('still returns the text when Lichess is down, and asks again next time', async () => {
    const env = createEnv();
    stubUpstreams({ ...workingUpstreams, lichess: () => new Response(null, { status: 429 }) });

    expect(await (await requestNotes(env)).json()).toMatchObject({ evaluation: null, isComplete: false });

    stubUpstreams(workingUpstreams);
    expect(await (await requestNotes(env)).json()).toMatchObject({ isComplete: true });
  });

  it('reports an upstream failure when both sources are down', async () => {
    const fail = () => new Response(null, { status: 503 });
    stubUpstreams({ ...workingUpstreams, wikibooks: fail, lichess: fail });

    const response = await requestNotes(createEnv());

    expect(response.status).toBe(502);
    expect(await response.json()).toMatchObject({ code: 'SOURCES_UNAVAILABLE' });
  });

  it('rejects illegal moves before contacting any source', async () => {
    const fetchStub = stubUpstreams(workingUpstreams);

    const response = await requestNotes(createEnv(), 'moves=e4,e4');

    expect(response.status).toBe(400);
    expect(fetchStub).not.toHaveBeenCalled();
  });

  it('limits how often one client may ask', async () => {
    const env = createEnv({ NOTES_LIMITER: { limit: async () => ({ success: false }) } });

    expect((await requestNotes(env)).status).toBe(429);
  });

  it('knows no other addresses', async () => {
    expect((await worker.fetch(new Request('https://server.test/'), createEnv())).status).toBe(404);
  });
});

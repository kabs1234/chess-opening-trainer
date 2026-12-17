import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import worker, { type Env } from '../src/index';
import { createEnv, createGeminiAnswer, createToken, PAGE_TEXT, stubUpstreams, workingUpstreams } from './fixtures';

const ITALIAN_BISHOP = 'opening=italian&scope=move&moves=e4,e5,Nf3,Nc6,Bc4';
const MOVES_MODE = `${ITALIAN_BISHOP}&mode=moves`;
const FACTS_MODE = `${ITALIAN_BISHOP}&mode=facts`;

type RequestOptions = { readonly token?: string | undefined; readonly query?: string };

function requestExplanation(env: Env, { token, query = ITALIAN_BISHOP }: RequestOptions): Promise<Response> {
  const headers = new Headers(token === undefined ? [] : [['Authorization', `Bearer ${token}`]]);
  return worker.fetch(new Request(`https://server.test/v1/explanations?${query}`, { headers }), env);
}

function readPrompts(fetchStub: ReturnType<typeof stubUpstreams>): ReadonlyArray<string> {
  return fetchStub.mock.calls
    .filter(([url]) => new URL(url).hostname === 'generativelanguage.googleapis.com')
    .map(([, options]) => String(options?.body));
}

describe('GET /v1/explanations', () => {
  beforeEach(() => void stubUpstreams(workingUpstreams));
  afterEach(() => void vi.unstubAllGlobals());

  it('explains a move from the collected sources', async () => {
    const fetchStub = stubUpstreams(workingUpstreams);

    const response = await requestExplanation(createEnv(), { token: await createToken() });

    expect(response.status).toBe(200);
    expect(await response.json()).toEqual({ text: 'The bishop aims at f7.' });
    const [prompt] = readPrompts(fetchStub);
    expect(prompt).not.toContain(PAGE_TEXT);
    expect(prompt).toContain('points the c4 bishop at f7');
    expect(prompt).toContain('+0.07');
    expect(prompt).toContain('attacks: pawn f7');
  });

  it('keeps user details out of the prompt', async () => {
    const fetchStub = stubUpstreams(workingUpstreams);

    await requestExplanation(createEnv(), { token: await createToken({ userId: 'secret-user' }) });

    expect(readPrompts(fetchStub)[0]).not.toContain('secret-user');
  });

  it('shares one generated explanation between users', async () => {
    const fetchStub = stubUpstreams(workingUpstreams);
    const env = createEnv();

    await requestExplanation(env, { token: await createToken({ userId: 'first' }) });
    await requestExplanation(env, { token: await createToken({ userId: 'second' }) });

    expect(readPrompts(fetchStub)).toHaveLength(1);
  });

  it('explains a whole opening from the notes on its moves', async () => {
    const fetchStub = stubUpstreams(workingUpstreams);

    await requestExplanation(createEnv(), {
      token: await createToken(),
      query: 'opening=italian&scope=opening&moves=e4,e5,Nf3,Nc6,Bc4',
    });

    expect(readPrompts(fetchStub)[0]).toContain('The knight develops towards the centre');
  });

  it.each([
    ['no token', async () => undefined],
    ['a broken token', async () => 'nonsense'],
    ['an expired token', () => createToken({ expiresAt: '-1h' })],
    ['a token of another project', () => createToken({ audience: 'another-project' })],
  ])('turns away %s', async (_, buildToken) => {
    const fetchStub = stubUpstreams(workingUpstreams);

    const response = await requestExplanation(createEnv(), { token: await buildToken() });

    expect(response.status).toBe(401);
    expect(readPrompts(fetchStub)).toHaveLength(0);
  });

  it.each([
    'opening=unknown&scope=move&moves=e4',
    'opening=italian&scope=poem&moves=e4',
    'opening=italian&scope=move',
    'opening=italian&scope=move&moves=a4',
    'opening=italian&scope=move&moves=e4&mode=poem',
    'opening=italian&scope=opening&moves=e4&mode=moves',
  ])(
    'rejects %s',
    async (query) => {
      expect((await requestExplanation(createEnv(), { token: await createToken(), query })).status).toBe(400);
    },
  );

  it('asks again when the answer mentions an invented move', async () => {
    const answers = ['Next comes Qxh7, winning.', 'The bishop aims at f7.'];
    stubUpstreams({ ...workingUpstreams, gemini: () => createGeminiAnswer(answers.shift() ?? '') });

    const response = await requestExplanation(createEnv(), { token: await createToken() });

    expect(await response.json()).toEqual({ text: 'The bishop aims at f7.' });
  });

  it('gives up when invented moves keep coming', async () => {
    stubUpstreams({ ...workingUpstreams, gemini: () => createGeminiAnswer('Next comes Qxh7, winning.') });

    const response = await requestExplanation(createEnv(), { token: await createToken() });

    expect(response.status).toBe(503);
    expect(await response.json()).toMatchObject({ code: 'AI_UNAVAILABLE' });
  });

  it('reports an overloaded model without storing anything', async () => {
    const env = createEnv();
    const token = await createToken();
    stubUpstreams({ ...workingUpstreams, gemini: () => new Response(null, { status: 503 }) });
    expect((await requestExplanation(env, { token })).status).toBe(503);

    stubUpstreams(workingUpstreams);
    expect((await requestExplanation(env, { token })).status).toBe(200);
  });

  it('stops a user after the daily number of new explanations', async () => {
    const env = createEnv();
    const token = await createToken();
    const today = new Date().toISOString().slice(0, 10);
    await env.NOTES.put(`usage:v1:user-1:${today}`, '60', { expirationTtl: 60 });

    const response = await requestExplanation(env, { token });

    expect(response.status).toBe(429);
    expect(await response.json()).toMatchObject({ code: 'DAILY_LIMIT_REACHED' });
  });

  it('asks no other source in the moves mode', async () => {
    const fetchStub = stubUpstreams(workingUpstreams);

    const response = await requestExplanation(createEnv(), { token: await createToken(), query: MOVES_MODE });

    expect(response.status).toBe(200);
    const hostnames = fetchStub.mock.calls.map(([url]) => new URL(url).hostname);
    expect(hostnames).not.toContain('lichess.org');
    expect(hostnames).not.toContain('en.wikibooks.org');
    expect(readPrompts(fetchStub)[0]).not.toContain('Italian Game');
  });

  it('keeps unknown moves in the answers of the moves mode', async () => {
    stubUpstreams({ ...workingUpstreams, gemini: () => createGeminiAnswer('Next comes Qxh7, winning.') });

    const response = await requestExplanation(createEnv(), { token: await createToken(), query: MOVES_MODE });

    expect(await response.json()).toEqual({ text: 'Next comes Qxh7, winning.' });
  });

  it('stores the answers of each mode separately', async () => {
    const fetchStub = stubUpstreams(workingUpstreams);
    const env = createEnv();
    const token = await createToken();

    await requestExplanation(env, { token });
    await requestExplanation(env, { token, query: MOVES_MODE });

    expect(readPrompts(fetchStub)).toHaveLength(2);
  });

  it('explains a move from the collected facts without the notes', async () => {
    const fetchStub = stubUpstreams(workingUpstreams);

    const response = await requestExplanation(createEnv(), { token: await createToken(), query: FACTS_MODE });

    expect(response.status).toBe(200);
    const [prompt] = readPrompts(fetchStub);
    expect(prompt).toContain('White moves the bishop from f1 to c4.');
    expect(prompt).toContain('After the move: Stockfish');
    expect(prompt).toContain('Most common replies in master games: ');
    expect(prompt).not.toContain(PAGE_TEXT);
    expect(prompt).not.toContain('points the c4 bishop at f7');
  });

  it('rejects invented moves in the facts mode', async () => {
    stubUpstreams({ ...workingUpstreams, gemini: () => createGeminiAnswer('Next comes Qxh7, winning.') });

    const response = await requestExplanation(createEnv(), { token: await createToken(), query: FACTS_MODE });

    expect(response.status).toBe(503);
  });
});

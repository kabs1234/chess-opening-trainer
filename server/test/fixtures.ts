import { exportJWK, generateKeyPair, SignJWT } from 'jose';
import { vi } from 'vitest';
import type { Env } from '../src/index';

export const PROJECT_ID = 'test-project';
export const PAGE_TEXT =
  'White develops the bishop to a good square where it controls a valuable diagonal and eyes f7.';
export const PAGE_URL = 'https://en.wikibooks.org/wiki/Some_page';

const KEY_ID = 'test-key';
const { publicKey, privateKey } = await generateKeyPair('RS256', { extractable: true });
const publicJwk = { ...(await exportJWK(publicKey)), kid: KEY_ID, alg: 'RS256' };

export type Upstreams = {
  readonly wikibooks: () => Response;
  readonly lichess: () => Response;
  readonly gemini: () => Response;
};

export const workingUpstreams: Upstreams = {
  wikibooks: () => Response.json({ query: { pages: [{ extract: PAGE_TEXT, fullurl: PAGE_URL }] } }),
  lichess: () => Response.json({ depth: 55, pvs: [{ moves: 'g8f6', cp: 7 }] }),
  gemini: () => createGeminiAnswer('The bishop aims at f7.'),
};

export function createGeminiAnswer(text: string): Response {
  return Response.json({ candidates: [{ content: { parts: [{ text }] } }] });
}

export function stubUpstreams(upstreams: Upstreams) {
  const fetchStub = vi.fn(async (url: string | URL, _options?: RequestInit) => {
    switch (new URL(url).hostname) {
      case 'lichess.org':
        return upstreams.lichess();
      case 'generativelanguage.googleapis.com':
        return upstreams.gemini();
      case 'www.googleapis.com':
        return Response.json({ keys: [publicJwk] });
      default:
        return upstreams.wikibooks();
    }
  });
  vi.stubGlobal('fetch', fetchStub);
  return fetchStub;
}

export function createEnv(overrides: Partial<Env> = {}): Env {
  const stored = new Map<string, string>();
  const allowEverything = { limit: async () => ({ success: true }) };
  return {
    NOTES: {
      get: async (key) => stored.get(key) ?? null,
      put: async (key, value) => void stored.set(key, value),
    },
    NOTES_LIMITER: allowEverything,
    AI_LIMITER: allowEverything,
    GEMINI_API_KEY: 'test-api-key',
    GEMINI_MODEL: 'test-model',
    FIREBASE_PROJECT_ID: PROJECT_ID,
    ...overrides,
  };
}

type TokenOptions = { readonly audience?: string; readonly expiresAt?: string; readonly userId?: string };

export function createToken({ audience = PROJECT_ID, expiresAt = '1h', userId = 'user-1' }: TokenOptions = {}) {
  return new SignJWT({})
    .setProtectedHeader({ alg: 'RS256', kid: KEY_ID })
    .setSubject(userId)
    .setIssuer(`https://securetoken.google.com/${audience}`)
    .setAudience(audience)
    .setIssuedAt()
    .setExpirationTime(expiresAt)
    .sign(privateKey);
}

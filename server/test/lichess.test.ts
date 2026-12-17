import { afterEach, describe, expect, it, vi } from 'vitest';
import { fetchMasterGames } from '../src/lichess';

const POSITION = { moves: ['e4'], fen: 'rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1' };

describe('fetchMasterGames', () => {
  afterEach(() => void vi.unstubAllGlobals());

  it('keeps the results and the replies', async () => {
    const reply = { uci: 'c7c5', san: 'c5', averageRating: 2396, white: 3, draws: 4, black: 2, game: null };
    vi.stubGlobal('fetch', async () => Response.json({ white: 5, draws: 6, black: 3, moves: [reply], topGames: [] }));

    expect(await fetchMasterGames(POSITION)).toEqual({
      white: 5,
      draws: 6,
      black: 3,
      moves: [{ san: 'c5', white: 3, draws: 4, black: 2 }],
    });
  });

  it('fails when Lichess refuses to answer', async () => {
    vi.stubGlobal('fetch', async () => new Response(null, { status: 401 }));

    await expect(fetchMasterGames(POSITION)).rejects.toThrow('401');
  });
});

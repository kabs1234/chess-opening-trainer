import { describe, expect, it } from 'vitest';
import { parsePosition } from '../src/position';

describe('parsePosition', () => {
  it('replays legal moves into a position', () => {
    expect(parsePosition('e4,e5,Nf3')).toEqual({
      moves: ['e4', 'e5', 'Nf3'],
      fen: 'rnbqkbnr/pppp1ppp/8/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq - 1 2',
    });
  });

  it('writes moves in standard notation', () => {
    expect(parsePosition('e4,c5,Nf3,d6,Bb5')?.moves.at(-1)).toBe('Bb5+');
  });

  it.each([null, '', 'e4,e4', 'hello', 'e4,,e5'])('rejects %s', (movesParam) => {
    expect(parsePosition(movesParam)).toBeUndefined();
  });

  it('rejects lines longer than thirty half-moves', () => {
    const knightDance = ['Nf3', 'Nf6', 'Ng1', 'Ng8'];
    const buildLine = (length: number): string =>
      Array.from({ length }, (_, i) => knightDance[i % knightDance.length]).join(',');

    expect(parsePosition(buildLine(30))).toBeDefined();
    expect(parsePosition(buildLine(31))).toBeUndefined();
  });
});

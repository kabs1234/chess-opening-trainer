import { describe, expect, it } from 'vitest';
import { describeFacts } from '../src/facts';
import type { PositionData } from '../src/positionData';

const NO_DATA = { before: undefined, after: undefined };

function splitMoves(moves: string): ReadonlyArray<string> {
  return moves.split(' ');
}

describe('describeFacts', () => {
  it.each([
    ['e4 e5 Nf3', 'White moves the knight from g1 to f3.'],
    ['e4 e5 Nf3 Nc6 Bc4 Bc5 O-O', 'White castles kingside.'],
    ['d4 d5 Nc3 Nc6 Bf4 Bf5 Qd2 Qd7 O-O-O', 'White castles queenside.'],
    ['e4 d5 exd5', 'White moves the pawn from e4 to d5 and captures a pawn.'],
    ['e4 e6 e5 d5 exd6', 'White moves the pawn from e5 to d6 and captures a pawn.'],
    ['e4 e5 Qh5 Nc6 Qxf7+', 'The move gives check.'],
  ])('describes the last move of %s', (moves, fact) => {
    expect(describeFacts(splitMoves(moves), NO_DATA)).toContain(fact);
  });

  it('names the pawn that a pawn break attacks', () => {
    expect(describeFacts(splitMoves('e4 e6 d4 d5 e5 c5'), NO_DATA)).toContain(
      'Pawn break: the pawn on c5 attacks the enemy pawn on d4.',
    );
  });

  it.each(['e4 e5', 'e4 e6 d4 d5 e5', 'e4 d5 exd5', 'e4 e5 Nf3'])('sees no pawn break in %s', (moves) => {
    expect(describeFacts(splitMoves(moves), NO_DATA).join('\n')).not.toContain('Pawn break');
  });

  it('reports the engine scores and the master games', () => {
    const before: PositionData = {
      evaluation: { centipawns: 18, depth: 70 },
      masters: {
        white: 40,
        draws: 40,
        black: 20,
        moves: [
          { san: 'e4', white: 20, draws: 20, black: 10 },
          { san: 'd4', white: 20, draws: 20, black: 10 },
        ],
      },
    };
    const after: PositionData = {
      evaluation: { centipawns: -5, depth: 60 },
      masters: {
        white: 20,
        draws: 20,
        black: 10,
        moves: [
          { san: 'c5', white: 10, draws: 10, black: 5 },
          { san: 'e5', white: 5, draws: 5, black: 3 },
          { san: 'e6', white: 3, draws: 3, black: 1 },
          { san: 'c6', white: 2, draws: 2, black: 1 },
        ],
      },
    };

    expect(describeFacts(['e4'], { before, after })).toEqual([
      'White moves the pawn from e2 to e4.',
      "Before the move: Stockfish, depth 70: +0.18 from White's point of view",
      "After the move: Stockfish, depth 60: -0.05 from White's point of view",
      'In master games, 50% of players chose this move here (50 of 100 games).',
      'Results of master games after this move: White won 40%, 40% were drawn, Black won 20%.',
      'Most common replies in master games: c5 (50%), e5 (26%), e6 (14%).',
    ]);
  });
});

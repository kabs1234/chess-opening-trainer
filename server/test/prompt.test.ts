import { describe, expect, it } from 'vitest';
import { findOpening } from '../src/openings';
import { parsePosition, type Position } from '../src/position';
import { buildMovePrompt, buildMovesOnlyPrompt } from '../src/prompt';
import { PAGE_TEXT, PAGE_URL } from './fixtures';

function createPosition(moves: string): Position {
  const position = parsePosition(moves.replaceAll(' ', ','));
  if (position === undefined) throw new Error(`Illegal moves: ${moves}`);
  return position;
}

describe('buildMovePrompt', () => {
  it('keeps the wording of the mixed prompt', () => {
    const opening = findOpening('italian');
    if (opening === undefined) throw new Error('The Italian Game is missing');

    const prompt = buildMovePrompt({
      opening,
      position: createPosition('e4 e5 Nf3 Nc6 Bc4'),
      notes: {
        note: { text: PAGE_TEXT, sourceUrl: PAGE_URL },
        evaluation: { centipawns: 7, depth: 55 },
        isComplete: true,
      },
    });

    expect(prompt).toMatchSnapshot();
  });
});

describe('buildMovesOnlyPrompt', () => {
  it('gives the model the moves and nothing else', () => {
    const prompt = buildMovesOnlyPrompt(createPosition('e4 e5 Nf3 Nc6 Bc4'));

    expect(prompt).toContain('3. Bc4, played by White');
    expect(prompt).toContain('Moves so far: e4 e5 Nf3 Nc6 Bc4.');
    expect(prompt).not.toMatch(/Italian|Stockfish|Wikibooks|SOURCES|f7/);
  });
});

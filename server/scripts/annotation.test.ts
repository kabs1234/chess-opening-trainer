import { describe, expect, it } from 'vitest';
import { buildAnnotationTable, buildAnswerKey, type Answer } from './annotation';

const MODES = ['moves', 'facts', 'mixed'] as const;
const ANSWERS: ReadonlyArray<Answer> = ['P01', 'P02', 'P03'].flatMap((positionId) =>
  MODES.map((mode) => ({
    positionId,
    moves: 'e4 e5 Nf3',
    mode,
    model: 'test-model',
    prompt: 'Explain the move.',
    text: `Says "${mode}"; for ${positionId}`,
    createdAt: '2026-12-17T00:00:00.000Z',
  })),
);

function readColumn(table: string, index: number): ReadonlyArray<string | undefined> {
  return table
    .trim()
    .split('\r\n')
    .slice(1)
    .map((row) => row.split(';')[index]);
}

describe('buildAnnotationTable', () => {
  it('hides the mode of every answer', () => {
    const table = buildAnnotationTable(ANSWERS.map((answer) => ({ ...answer, text: 'Same text' })));

    expect(table).not.toMatch(/moves-only|facts|mixed|test-model/);
  });

  it('keeps the answers to one position together but in no fixed order of modes', () => {
    const key = buildAnswerKey(ANSWERS);

    expect(readColumn(key, 1)).toEqual(['P01', 'P01', 'P01', 'P02', 'P02', 'P02', 'P03', 'P03', 'P03']);
    const orders = ['P01', 'P02', 'P03'].map((_, i) => readColumn(key, 2).slice(i * 3, i * 3 + 3).join());
    expect(new Set(orders).size).toBeGreaterThan(1);
  });

  it('gives an answer the same number in the table and in the key', () => {
    const numbers = readColumn(buildAnnotationTable(ANSWERS), 0);

    expect(numbers).toEqual(readColumn(buildAnswerKey(ANSWERS), 0));
    expect(new Set(numbers).size).toBe(ANSWERS.length);
  });

  it('does not depend on the order in which the answers arrived', () => {
    expect(buildAnnotationTable(ANSWERS.toReversed())).toBe(buildAnnotationTable(ANSWERS));
  });

  it('quotes separators and quotation marks for Excel', () => {
    const table = buildAnnotationTable(ANSWERS);

    expect(table.startsWith('\uFEFF')).toBe(true);
    expect(table).toContain('"Says ""facts""; for P02"');
  });
});

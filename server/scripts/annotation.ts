import { createHash } from 'node:crypto';
import type { Mode } from '../src/explanations';

const SEPARATOR = ';';
const LINE_END = '\r\n';
const EXCEL_UTF8_MARK = '\uFEFF';
const TABLE_HEADER = [
  'answer_id',
  'position_id',
  'moves',
  'answer',
  'claims_total',
  'claims_correct',
  'claims_wrong',
  'claims_invented',
  'reference_points_total',
  'reference_points_covered',
  'comment',
] as const;
const KEY_HEADER = ['answer_id', 'position_id', 'mode', 'model'] as const;

export type Answer = {
  readonly positionId: string;
  readonly moves: string;
  readonly mode: Mode;
  readonly model: string;
  readonly prompt: string;
  readonly text: string;
  readonly createdAt: string;
};

type NumberedAnswer = Answer & { readonly answerId: string };

export function buildAnnotationTable(answers: ReadonlyArray<Answer>): string {
  const rows = numberInBlindOrder(answers).map(({ answerId, positionId, moves, text }) => [
    answerId,
    positionId,
    moves,
    text,
  ]);
  return formatTable(TABLE_HEADER, rows);
}

export function buildAnswerKey(answers: ReadonlyArray<Answer>): string {
  const rows = numberInBlindOrder(answers).map(({ answerId, positionId, mode, model }) => [
    answerId,
    positionId,
    mode,
    model,
  ]);
  return formatTable(KEY_HEADER, rows);
}

function numberInBlindOrder(answers: ReadonlyArray<Answer>): ReadonlyArray<NumberedAnswer> {
  return answers
    .toSorted((first, second) => compareText(buildSortKey(first), buildSortKey(second)))
    .map((answer, i) => ({ ...answer, answerId: `A${String(i + 1).padStart(3, '0')}` }));
}

function buildSortKey({ positionId, mode }: Answer): string {
  return `${positionId}:${createHash('sha256').update(`${positionId}:${mode}`).digest('hex')}`;
}

function compareText(first: string, second: string): number {
  if (first === second) return 0;
  return first < second ? -1 : 1;
}

function formatTable(header: ReadonlyArray<string>, rows: ReadonlyArray<ReadonlyArray<string>>): string {
  const lines = [header, ...rows].map((row) =>
    header.map((_, i) => quoteCell(row[i] ?? '')).join(SEPARATOR),
  );
  return `${EXCEL_UTF8_MARK}${lines.join(LINE_END)}${LINE_END}`;
}

function quoteCell(value: string): string {
  return /[";\r\n]/.test(value) ? `"${value.replaceAll('"', '""')}"` : value;
}

import { appendFileSync, existsSync, readFileSync } from 'node:fs';
import { setTimeout as pause } from 'node:timers/promises';
import { gatherFacts, Mode } from '../src/explanations';
import { generateText, type GeminiSettings } from '../src/gemini';
import { findOpening } from '../src/openings';
import { parsePosition, type Position } from '../src/position';
import { findPositionData } from '../src/positionData';
import { buildFactsPrompt, buildMovePrompt, buildMovesOnlyPrompt } from '../src/prompt';
import type { Answer } from './annotation';
import type { EvaluatedPosition } from './positions';

const WRANGLER_CONFIG = new URL('../wrangler.jsonc', import.meta.url);
const GEMINI_PAUSE_MILLISECONDS = 5_000;
const RETRY_PAUSES_MILLISECONDS = [15_000, 30_000, 60_000, 120_000] as const;
const PERMANENT_REFUSAL = /answered 4(?!29)\d\d/;

function readGeminiSettings(): GeminiSettings {
  const apiKey = process.env['GEMINI_API_KEY'];
  if (!apiKey) throw new Error('Set GEMINI_API_KEY in the environment or in the .env file of the project root');

  const config: { vars: { GEMINI_MODEL: string } } = JSON.parse(readFileSync(WRANGLER_CONFIG, 'utf8'));
  return { GEMINI_API_KEY: apiKey, GEMINI_MODEL: config.vars.GEMINI_MODEL };
}

export async function generateMissingAnswers(
  positions: ReadonlyArray<EvaluatedPosition>,
  answersFile: string,
): Promise<ReadonlyArray<Answer>> {
  const settings = readGeminiSettings();
  const finished = new Set(readAnswers(answersFile).map(({ positionId, mode }) => `${positionId}:${mode}`));
  for (const position of positions) {
    for (const mode of Object.values(Mode)) {
      if (finished.has(`${position.id}:${mode}`)) continue;

      const answer = await generateAnswer(position, { mode, settings });
      appendFileSync(answersFile, `${JSON.stringify(answer)}\n`);
      console.info(`Answer: ${position.id} ${mode}`);
      await pause(GEMINI_PAUSE_MILLISECONDS);
    }
  }
  return readAnswers(answersFile);
}

async function generateAnswer(
  position: EvaluatedPosition,
  { mode, settings }: { readonly mode: Mode; readonly settings: GeminiSettings },
): Promise<Answer> {
  const prompt = buildPrompt(position, mode);
  const text = await retry(() => generateNonEmptyText(prompt, settings));
  return {
    positionId: position.id,
    moves: position.moves,
    mode,
    model: settings.GEMINI_MODEL,
    prompt,
    text,
    createdAt: new Date().toISOString(),
  };
}

function buildPrompt({ openingId, moves }: EvaluatedPosition, mode: Mode): string {
  const position = replayMoves(moves);
  switch (mode) {
    case Mode.Moves:
      return buildMovesOnlyPrompt(position);
    case Mode.Facts:
      return buildFactsPrompt(position, gatherFacts(position));
    case Mode.Mixed:
      return buildMixedPrompt(openingId, position);
  }
}

function buildMixedPrompt(openingId: string, position: Position): string {
  const opening = findOpening(openingId);
  const evaluation = findPositionData(position.moves)?.evaluation;
  if (!opening || !evaluation) throw new Error(`Sources are incomplete for ${position.moves.join(' ')}`);
  return buildMovePrompt({ opening, position, evaluation });
}

async function generateNonEmptyText(prompt: string, settings: GeminiSettings): Promise<string> {
  const text = await generateText(prompt, settings);
  if (text === '') throw new Error('Gemini gave an empty answer');
  return text;
}

export async function retry<T>(request: () => Promise<T>): Promise<T> {
  for (const retryPause of RETRY_PAUSES_MILLISECONDS) {
    try {
      return await request();
    } catch (error: unknown) {
      const reason = error instanceof Error ? error.message : String(error);
      if (PERMANENT_REFUSAL.test(reason)) throw error;
      console.warn(`Waiting ${retryPause / 1_000} s: ${reason}`);
      await pause(retryPause);
    }
  }
  return request();
}

function readAnswers(answersFile: string): ReadonlyArray<Answer> {
  if (!existsSync(answersFile)) return [];
  return readFileSync(answersFile, 'utf8')
    .split('\n')
    .filter((line) => line !== '')
    .map((line) => JSON.parse(line));
}

export function replayMoves(moves: string): Position {
  const position = parsePosition(moves.replaceAll(' ', ','));
  if (position === undefined) throw new Error(`Illegal moves: ${moves}`);
  return position;
}

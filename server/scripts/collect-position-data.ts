import { existsSync, readFileSync, writeFileSync } from 'node:fs';
import { setTimeout as pause } from 'node:timers/promises';
import { Chess } from 'chess.js';
import builtInNotes from '../../app/src/main/assets/built_in_notes.json';
import { fetchEvaluation, fetchMasterGames } from '../src/lichess';
import type { Position } from '../src/position';
import type { PositionData } from '../src/positionData';

const OUTPUT_FILE = new URL('../src/data/position_data.json', import.meta.url);
const PAUSE_MILLISECONDS = 1_500;

const collected: Record<string, PositionData> = existsSync(OUTPUT_FILE)
  ? JSON.parse(readFileSync(OUTPUT_FILE, 'utf8'))
  : {};

for (const line of ['', ...Object.keys(builtInNotes.moves)]) {
  if (line in collected) continue;

  collected[line] = await collectPositionData(replayLine(line));
  writeFileSync(OUTPUT_FILE, `${JSON.stringify(collected, null, 2)}\n`);
  console.info(`Collected: ${line || 'starting position'}`);
}

async function collectPositionData(position: Position): Promise<PositionData> {
  const evaluation = await fetchEvaluation(position);
  await pause(PAUSE_MILLISECONDS);
  const masters = await fetchMasterGames(position);
  await pause(PAUSE_MILLISECONDS);
  return { evaluation, masters };
}

function replayLine(line: string): Position {
  const game = new Chess();
  const moves = line.split(' ').filter((move) => move !== '');
  moves.forEach((move) => game.move(move));
  return { moves, fen: game.fen() };
}

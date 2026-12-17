import collectedPositions from './data/position_data.json';
import type { Evaluation, MasterGames } from './lichess';

export type PositionData = {
  readonly evaluation: Evaluation | null;
  readonly masters: MasterGames | null;
};

const POSITIONS: Readonly<Record<string, PositionData>> = collectedPositions;

export function findPositionData(moves: ReadonlyArray<string>): PositionData | undefined {
  return POSITIONS[moves.join(' ')];
}

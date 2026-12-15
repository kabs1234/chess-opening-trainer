import { Chess } from 'chess.js';

const MAX_HALF_MOVES = 30;

export type Position = {
  readonly moves: ReadonlyArray<string>;
  readonly fen: string;
};

export function parsePosition(movesParam: string | null): Position | undefined {
  const requestedMoves = movesParam?.split(',') ?? [];
  if (requestedMoves.length === 0 || requestedMoves.length > MAX_HALF_MOVES) return undefined;

  return replayMoves(requestedMoves);
}

function replayMoves(requestedMoves: ReadonlyArray<string>): Position | undefined {
  const game = new Chess();
  try {
    requestedMoves.forEach((move) => game.move(move));
  } catch (error: unknown) {
    if (error instanceof Error) return undefined;
    throw error;
  }
  return { moves: game.history(), fen: game.fen() };
}

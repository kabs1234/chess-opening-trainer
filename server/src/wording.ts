import type { PieceSymbol } from 'chess.js';
import type { Evaluation } from './lichess';

const CENTIPAWNS_PER_PAWN = 100;

export const PIECE_NAMES: Readonly<Record<PieceSymbol, string>> = {
  p: 'pawn',
  n: 'knight',
  b: 'bishop',
  r: 'rook',
  q: 'queen',
  k: 'king',
};

export function describeEvaluation({ centipawns, mate, depth }: Evaluation): string {
  if (centipawns === undefined) return `Stockfish, depth ${depth}: mate in ${Math.abs(mate ?? 0)}`;

  const pawns = centipawns / CENTIPAWNS_PER_PAWN;
  return `Stockfish, depth ${depth}: ${pawns < 0 ? '' : '+'}${pawns.toFixed(2)} from White's point of view`;
}

import { Chess, type Move, type Square } from 'chess.js';
import type { GameResults, MasterGames } from './lichess';
import type { PositionData } from './positionData';
import { describeEvaluation, PIECE_NAMES } from './wording';

const MAX_REPLIES = 3;

type SurroundingData = {
  readonly before: PositionData | undefined;
  readonly after: PositionData | undefined;
};

export function describeFacts(
  moves: ReadonlyArray<string>,
  { before, after }: SurroundingData,
): ReadonlyArray<string> {
  return [
    ...describeBoardChanges(moves),
    ...(before?.evaluation ? [`Before the move: ${describeEvaluation(before.evaluation)}`] : []),
    ...(after?.evaluation ? [`After the move: ${describeEvaluation(after.evaluation)}`] : []),
    ...(before?.masters ? describePopularity(moves.at(-1), before.masters) : []),
    ...(after?.masters ? describeMasterGames(after.masters) : []),
  ];
}

function describeBoardChanges(moves: ReadonlyArray<string>): ReadonlyArray<string> {
  const game = new Chess();
  moves.forEach((move) => game.move(move));
  const lastMove = game.history({ verbose: true }).at(-1);
  if (lastMove === undefined) return [];

  const attackedPawns = findPawnsAttackedByBreak(game, lastMove);
  return [
    describeMovement(lastMove),
    ...attackedPawns.map((square) => `Pawn break: the pawn on ${lastMove.to} attacks the enemy pawn on ${square}.`),
    ...(game.isCheck() ? ['The move gives check.'] : []),
  ];
}

function describeMovement(move: Move): string {
  const mover = move.color === 'w' ? 'White' : 'Black';
  if (move.isKingsideCastle()) return `${mover} castles kingside.`;
  if (move.isQueensideCastle()) return `${mover} castles queenside.`;

  const capture = move.captured === undefined ? '' : ` and captures a ${PIECE_NAMES[move.captured]}`;
  return `${mover} moves the ${PIECE_NAMES[move.piece]} from ${move.from} to ${move.to}${capture}.`;
}

function findPawnsAttackedByBreak(game: Chess, { color, piece, captured, to }: Move): ReadonlyArray<Square> {
  if (piece !== 'p' || captured !== undefined) return [];

  return game
    .board()
    .flat()
    .filter((target) => target !== null)
    .filter((target) => target.type === 'p' && target.color !== color)
    .filter((target) => game.attackers(target.square, color).includes(to))
    .map((target) => target.square);
}

function describePopularity(san: string | undefined, games: MasterGames): ReadonlyArray<string> {
  const playedMove = games.moves.find((move) => move.san === san);
  if (playedMove === undefined) return [];

  const chosen = countGames(playedMove);
  const total = countGames(games);
  return [
    `In master games, ${formatShare(chosen, total)} of players chose this move here (${chosen} of ${total} games).`,
  ];
}

function describeMasterGames(games: MasterGames): ReadonlyArray<string> {
  const total = countGames(games);
  if (total === 0) return [];

  const replies = games.moves
    .slice(0, MAX_REPLIES)
    .map((reply) => `${reply.san} (${formatShare(countGames(reply), total)})`);
  return [
    `Results of master games after this move: White won ${formatShare(games.white, total)}, ${formatShare(games.draws, total)} were drawn, Black won ${formatShare(games.black, total)}.`,
    ...(replies.length > 0 ? [`Most common replies in master games: ${replies.join(', ')}.`] : []),
  ];
}

function countGames({ white, draws, black }: GameResults): number {
  return white + draws + black;
}

function formatShare(part: number, total: number): string {
  return `${Math.round((part / total) * 100)}%`;
}

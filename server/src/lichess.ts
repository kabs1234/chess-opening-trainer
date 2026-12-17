import type { Position } from './position';
import { fetchSource, readField, readFirst, requireSuccess } from './source';

const CLOUD_EVALUATION_URL = 'https://lichess.org/api/cloud-eval';
const MASTER_GAMES_URL = 'https://explorer.lichess.org/masters';
const NOT_FOUND = 404;

export type Evaluation = {
  readonly centipawns?: number;
  readonly mate?: number;
  readonly depth: number;
};

export type GameResults = {
  readonly white: number;
  readonly draws: number;
  readonly black: number;
};

export type MasterMove = GameResults & { readonly san: string };

export type MasterGames = GameResults & { readonly moves: ReadonlyArray<MasterMove> };

export async function fetchEvaluation({ fen }: Position): Promise<Evaluation | null> {
  const url = new URL(CLOUD_EVALUATION_URL);
  url.searchParams.set('fen', fen);
  const response = await fetchSource(url);
  if (response.status === NOT_FOUND) return null;

  return parseEvaluation(await requireSuccess(response).json());
}

function parseEvaluation(body: unknown): Evaluation | null {
  const depth = readField(body, 'depth');
  const bestLine = readFirst(readField(body, 'pvs'));
  const centipawns = readField(bestLine, 'cp');
  const mate = readField(bestLine, 'mate');
  if (typeof depth !== 'number') return null;
  if (typeof centipawns === 'number') return { centipawns, depth };
  return typeof mate === 'number' ? { mate, depth } : null;
}

export async function fetchMasterGames({ fen }: Position): Promise<MasterGames | null> {
  const url = new URL(MASTER_GAMES_URL);
  url.searchParams.set('fen', fen);
  url.searchParams.set('topGames', '0');
  return parseMasterGames(await requireSuccess(await fetchSource(url)).json());
}

function parseMasterGames(body: unknown): MasterGames | null {
  const results = parseResults(body);
  const moves = readField(body, 'moves');
  if (results === null || !Array.isArray(moves)) return null;

  return { ...results, moves: moves.map(parseMasterMove).filter((move) => move !== null) };
}

function parseMasterMove(body: unknown): MasterMove | null {
  const san = readField(body, 'san');
  const results = parseResults(body);
  return typeof san === 'string' && results !== null ? { san, ...results } : null;
}

function parseResults(body: unknown): GameResults | null {
  const white = readField(body, 'white');
  const draws = readField(body, 'draws');
  const black = readField(body, 'black');
  if (typeof white !== 'number' || typeof draws !== 'number' || typeof black !== 'number') return null;
  return { white, draws, black };
}

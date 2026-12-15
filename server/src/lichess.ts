import type { Position } from './position';
import { fetchSource, readField, readFirst, requireSuccess } from './source';

const CLOUD_EVALUATION_URL = 'https://lichess.org/api/cloud-eval';
const NOT_FOUND = 404;

export type Evaluation = {
  readonly centipawns?: number;
  readonly mate?: number;
  readonly depth: number;
};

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

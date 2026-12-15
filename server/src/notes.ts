import { fetchEvaluation, type Evaluation } from './lichess';
import type { Position } from './position';
import type { KeyValueStore } from './store';
import { fetchNote, type Note } from './wikibooks';

const CACHE_SECONDS = 180 * 24 * 60 * 60;
const CACHE_PREFIX = 'notes:v1:';

export type PositionNotes = {
  readonly note: Note | null;
  readonly evaluation: Evaluation | null;
  readonly isComplete: boolean;
};

export async function loadNotes(position: Position, store: KeyValueStore): Promise<PositionNotes | undefined> {
  const cacheKey = CACHE_PREFIX + position.moves.join(' ');
  const cached = await store.get(cacheKey);
  if (cached !== null) return JSON.parse(cached);

  const notes = await gatherNotes(position);
  if (notes?.isComplete) await store.put(cacheKey, JSON.stringify(notes), { expirationTtl: CACHE_SECONDS });
  return notes;
}

async function gatherNotes(position: Position): Promise<PositionNotes | undefined> {
  const [note, evaluation] = await Promise.allSettled([fetchNote(position), fetchEvaluation(position)]);
  [note, evaluation].forEach((result) => {
    if (result.status === 'rejected') console.warn('Source failed', String(result.reason));
  });
  if (note.status === 'rejected' && evaluation.status === 'rejected') return undefined;

  return {
    note: note.status === 'fulfilled' ? note.value : null,
    evaluation: evaluation.status === 'fulfilled' ? evaluation.value : null,
    isComplete: note.status === 'fulfilled' && evaluation.status === 'fulfilled',
  };
}

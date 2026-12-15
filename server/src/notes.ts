import { fetchEvaluation, type Evaluation } from './lichess';
import type { Position } from './position';
import { fetchNote, type Note } from './wikibooks';

const CACHE_SECONDS = 180 * 24 * 60 * 60;
const CACHE_PREFIX = 'notes:v1:';

export type NotesStore = {
  get(key: string): Promise<string | null>;
  put(key: string, value: string, options: { expirationTtl: number }): Promise<void>;
};

export type PositionNotes = {
  readonly note: Note | null;
  readonly evaluation: Evaluation | null;
  readonly isComplete: boolean;
};

export async function loadNotesJson(position: Position, store: NotesStore): Promise<string | undefined> {
  const cacheKey = CACHE_PREFIX + position.moves.join(' ');
  const cached = await store.get(cacheKey);
  if (cached !== null) return cached;

  const notes = await gatherNotes(position);
  if (notes === undefined) return undefined;

  const json = JSON.stringify(notes);
  if (notes.isComplete) await store.put(cacheKey, json, { expirationTtl: CACHE_SECONDS });
  return json;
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

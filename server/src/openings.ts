import builtInNotes from '../../app/src/main/assets/built_in_notes.json';

const OPENING_IDEAS: Readonly<Record<string, string>> = builtInNotes.openings;
const MOVE_IDEAS: Readonly<Record<string, string>> = builtInNotes.moves;

const EXPLAINED_OPENINGS: Readonly<Record<string, Omit<Opening, 'idea'>>> = {
  italian: { name: 'Italian Game', side: 'White' },
  qgd: { name: "Queen's Gambit Declined", side: 'White' },
  'french-advance': { name: 'French Defense: Advance', side: 'Black' },
  'kings-indian': { name: "King's Indian Defense", side: 'Black' },
};

export type Opening = {
  readonly name: string;
  readonly side: 'White' | 'Black';
  readonly idea: string;
};

export function findOpening(id: string): Opening | undefined {
  if (!Object.hasOwn(EXPLAINED_OPENINGS, id)) return undefined;

  const opening = EXPLAINED_OPENINGS[id];
  const idea = OPENING_IDEAS[id];
  return opening && idea ? { ...opening, idea } : undefined;
}

export function findMoveIdea(moves: ReadonlyArray<string>): string | undefined {
  return MOVE_IDEAS[moves.join(' ')];
}

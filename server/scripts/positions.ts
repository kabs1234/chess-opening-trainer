export type EvaluatedPosition = {
  readonly id: string;
  readonly openingId: string;
  readonly moves: string;
};

const LINES: Readonly<Record<string, ReadonlyArray<string>>> = {
  italian: [
    'e4 e5 Nf3 Nc6 Bc4',
    'e4 e5 Nf3 Nc6 Bc4 Bc5',
    'e4 e5 Nf3 Nc6 Bc4 Bc5 c3',
    'e4 e5 Nf3 Nc6 Bc4 Bc5 c3 Nf6 d3',
    'e4 e5 Nf3 Nc6 Bc4 Nf6',
    'e4 e5 Nf3 d6',
    'e4 e5 Nf3 d6 d4',
    'e4 e5 Nf3 d6 d4 exd4',
  ],
  qgd: ['d4 d5 c4', 'd4 d5 c4 e6', 'd4 d5 c4 e6 Nc3', 'd4 d5 c4 e6 Nc3 Nf6'],
  'french-advance': ['e4 e6', 'e4 e6 d4 d5 e5', 'e4 e6 d4 d5 e5 c5'],
  'kings-indian': [
    'd4 Nf6 c4 g6',
    'd4 Nf6 c4 g6 Nc3 Bg7 e4 d6',
    'd4 Nf6 c4 g6 Nc3 Bg7 e4 d6 Nf3 O-O',
    'd4 Nf6 c4 g6 Nc3 Bg7 e4 d6 Nf3 O-O Be2 e5',
  ],
};

export const EVALUATED_POSITIONS: ReadonlyArray<EvaluatedPosition> = Object.entries(LINES)
  .flatMap(([openingId, lines]) => lines.map((moves) => ({ openingId, moves })))
  .map((position, i) => ({ id: `P${String(i + 1).padStart(2, '0')}`, ...position }));

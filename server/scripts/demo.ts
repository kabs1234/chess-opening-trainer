import { mkdirSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { Mode } from '../src/explanations';
import { fetchNote } from '../src/wikibooks';
import type { Answer } from './annotation';
import { generateMissingAnswers, replayMoves, retry } from './answers';
import { EVALUATED_POSITIONS, type EvaluatedPosition } from './positions';

const MAX_REFERENCE_PARAGRAPHS = 3;
const TITLES: Readonly<Record<string, string>> = {
  P01: 'Italian Game',
  P07: 'Philidor Defence',
  P09: "Queen's Gambit",
  P15: 'French Defence, Advance Variation',
  P18: "King's Indian Defence",
};
const REMARKS: Readonly<Record<string, string>> = {
  P07: '*The app stores this line as a sideline of the Italian Game, so mode 3 received the Italian Game plan.*',
};
const OUTPUT_DIRECTORY = resolve('research/demo');
const MODE_TITLES: Readonly<Record<Mode, string>> = {
  [Mode.Moves]: 'Mode 1: moves only',
  [Mode.Facts]: 'Mode 2: facts',
  [Mode.Mixed]: 'Mode 3: notes + engine score',
};
const INTRODUCTION = `# Explaining chess opening moves: three ways to prompt an LLM

The same model explains the same move three times. Only the information in the prompt changes.

- **Mode 1: moves only.** The model sees the moves and relies on its memory.
- **Mode 2: facts.** It also gets engine scores before and after the move, master game statistics, and what the move does on the board. It is told to use nothing else.
- **Mode 3: notes + engine score.** It gets the app's own short notes on the opening and the move, the pieces the moved piece attacks and defends, and the engine score.

Wikibooks is the reference for checking the answers. Its text is not in any prompt. The answers are the model's first replies, unedited.`;

const positions = EVALUATED_POSITIONS.filter(({ id }) => id in TITLES);
mkdirSync(OUTPUT_DIRECTORY, { recursive: true });
const answers = await generateMissingAnswers(positions, resolve(OUTPUT_DIRECTORY, 'answers.jsonl'));
const sections: string[] = [];
for (const [i, position] of positions.entries()) {
  sections.push(`## ${i + 1}. ${await describePosition(position, answers)}`);
}
const models = [...new Set(answers.map(({ model }) => model))].join(', ');
writeFileSync(
  resolve(OUTPUT_DIRECTORY, 'comparison.md'),
  `${INTRODUCTION}\n\nModel: ${models}.\n\n${sections.join('\n\n')}\n`,
);

async function describePosition(position: EvaluatedPosition, allAnswers: ReadonlyArray<Answer>): Promise<string> {
  const reference = await retry(() => fetchNote(replayMoves(position.moves)));
  if (reference === null) throw new Error(`Wikibooks has no text for ${position.moves}`);

  const explanations = Object.values(Mode)
    .toSorted((first, second) => MODE_TITLES[first].localeCompare(MODE_TITLES[second]))
    .map((mode) => `**${MODE_TITLES[mode]}**\n\n${findText(allAnswers, { positionId: position.id, mode })}`);
  return [
    TITLES[position.id] ?? position.id,
    `**Moves:** ${numberMoves(position.moves.split(' '))}`,
    ...(position.id in REMARKS ? [REMARKS[position.id]] : []),
    ...explanations,
    `**Reference: Wikibooks** ([excerpt](${reference.sourceUrl}), CC BY-SA 4.0)`,
    quoteExcerpt(reference.text),
  ].join('\n\n');
}

function quoteExcerpt(text: string): string {
  return text
    .split('\n')
    .slice(0, MAX_REFERENCE_PARAGRAPHS)
    .filter((paragraph) => !paragraph.endsWith(':'))
    .map((paragraph) => `> ${paragraph.replace(/^(\d+)\. /, '$1\\. ')}`)
    .join('\n>\n');
}

function findText(
  allAnswers: ReadonlyArray<Answer>,
  { positionId, mode }: Pick<Answer, 'positionId' | 'mode'>,
): string {
  const answer = allAnswers.find((candidate) => candidate.positionId === positionId && candidate.mode === mode);
  if (answer === undefined) throw new Error(`No ${mode} answer for ${positionId}`);
  return answer.text;
}

function numberMoves(moves: ReadonlyArray<string>): string {
  return moves
    .map((move, i) => {
      const numbered = i % 2 === 0 ? `${i / 2 + 1}. ${move}` : move;
      return i === moves.length - 1 ? `**${numbered}**` : numbered;
    })
    .join(' ');
}

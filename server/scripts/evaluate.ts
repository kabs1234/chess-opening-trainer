import { existsSync, mkdirSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { setTimeout as pause } from 'node:timers/promises';
import { fetchArticle } from '../src/wikibooks';
import { buildAnnotationTable, buildAnswerKey, type Answer } from './annotation';
import { generateMissingAnswers, replayMoves, retry } from './answers';
import { EVALUATED_POSITIONS } from './positions';

const OUTPUT_DIRECTORY = resolve(process.argv[2] ?? 'research');
const ANSWERS_FILE = resolve(OUTPUT_DIRECTORY, 'answers.jsonl');
const REFERENCE_FILE = resolve(OUTPUT_DIRECTORY, 'wikibooks_reference.md');
const TABLE_FILE = resolve(OUTPUT_DIRECTORY, 'annotation.csv');
const KEY_FILE = resolve(OUTPUT_DIRECTORY, 'annotation_key.csv');
const MIN_REFERENCE_LENGTH = 700;
const SOURCE_PAUSE_MILLISECONDS = 3_000;

mkdirSync(OUTPUT_DIRECTORY, { recursive: true });
if (!existsSync(REFERENCE_FILE)) writeFileSync(REFERENCE_FILE, await buildReference());
writeTableOnce(await generateMissingAnswers(EVALUATED_POSITIONS, ANSWERS_FILE));

async function buildReference(): Promise<string> {
  const sections: string[] = [];
  for (const { id, moves } of EVALUATED_POSITIONS) {
    const article = await retry(() => fetchArticle(replayMoves(moves)));
    if (article === null || article.text.length < MIN_REFERENCE_LENGTH) {
      throw new Error(`Wikibooks says too little about ${moves}`);
    }
    sections.push(`## ${id}: ${moves}\n\nSource: ${article.sourceUrl}\n\n${article.text}\n`);
    console.info(`Reference: ${id}`);
    await pause(SOURCE_PAUSE_MILLISECONDS);
  }
  return `# Wikibooks reference\n\nTexts from Chess Opening Theory on Wikibooks, CC BY-SA 4.0.\n\n${sections.join('\n')}`;
}

function writeTableOnce(answers: ReadonlyArray<Answer>): void {
  if (existsSync(TABLE_FILE)) {
    console.info(`${TABLE_FILE} already exists and was left as it is`);
    return;
  }
  writeFileSync(KEY_FILE, buildAnswerKey(answers));
  writeFileSync(TABLE_FILE, buildAnnotationTable(answers));
}

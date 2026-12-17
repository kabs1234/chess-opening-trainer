import type { Position } from './position';
import { fetchSource, readField, readFirst, requireSuccess } from './source';

const API_URL = 'https://en.wikibooks.org/w/api.php';
const ROOT_TITLE = 'Chess Opening Theory';
const MIN_EXCERPT_LENGTH = 80;
const MAX_EXCERPT_LENGTH = 800;
const HEADING = /^=+\s*(.*?)\s*=+$/;
const CLOSING_SECTION = /^(theory table|statistics|references|external links|see also|footnotes)/i;

export type Note = {
  readonly text: string;
  readonly sourceUrl: string;
};

export async function fetchNote(position: Position): Promise<Note | null> {
  const page = await fetchPage(position);
  const text = page === null ? undefined : buildExcerpt(page.text);
  return page === null || text === undefined ? null : { text, sourceUrl: page.sourceUrl };
}

export async function fetchArticle(position: Position): Promise<Note | null> {
  const page = await fetchPage(position);
  return page === null ? null : { text: buildArticle(page.text), sourceUrl: page.sourceUrl };
}

async function fetchPage({ moves }: Position): Promise<Note | null> {
  const response = requireSuccess(await fetchSource(buildApiUrl(moves)));
  const page = readFirst(readField(readField(await response.json(), 'query'), 'pages'));
  const extract = readField(page, 'extract');
  const sourceUrl = readField(page, 'fullurl');
  return typeof extract === 'string' && typeof sourceUrl === 'string' ? { text: extract, sourceUrl } : null;
}

function buildApiUrl(moves: ReadonlyArray<string>): URL {
  const url = new URL(API_URL);
  url.search = new URLSearchParams({
    action: 'query',
    format: 'json',
    formatversion: '2',
    redirects: '1',
    prop: 'extracts|info',
    explaintext: '1',
    inprop: 'url',
    titles: buildPageTitle(moves),
  }).toString();
  return url;
}

export function buildPageTitle(moves: ReadonlyArray<string>): string {
  const segments = moves.map((move, i) => {
    const moveNumber = Math.floor(i / 2) + 1;
    const separator = i % 2 === 0 ? '. ' : '...';
    return `${moveNumber}${separator}${move.replace(/[+#]$/, '')}`;
  });
  return [ROOT_TITLE, ...segments].join('/');
}

export function buildArticle(pageText: string): string {
  return readOpeningParagraphs(pageText).join('\n\n');
}

export function buildExcerpt(pageText: string): string | undefined {
  const paragraphs = readOpeningParagraphs(pageText);
  const [firstParagraph = ''] = paragraphs;
  const excerpt =
    firstParagraph.length > MAX_EXCERPT_LENGTH ? cutAtSentenceEnd(firstParagraph) : joinWhileFitting(paragraphs);

  return excerpt.length < MIN_EXCERPT_LENGTH ? undefined : excerpt;
}

function readOpeningParagraphs(pageText: string): ReadonlyArray<string> {
  const lines = pageText.split('\n').map((line) => line.trim());
  const closingIndex = lines.findIndex((line) => CLOSING_SECTION.test(HEADING.exec(line)?.[1] ?? ''));
  const openingLines = closingIndex === -1 ? lines : lines.slice(0, closingIndex);
  return openingLines.filter((line) => line !== '' && !HEADING.test(line));
}

function cutAtSentenceEnd(paragraph: string): string {
  const candidate = paragraph.slice(0, MAX_EXCERPT_LENGTH);
  const sentences = /^.*[a-z)]\.(?=\s|$)/s.exec(candidate);
  return sentences?.[0] ?? candidate;
}

function joinWhileFitting(paragraphs: ReadonlyArray<string>): string {
  const overflowIndex = paragraphs.findIndex(
    (_, i) => paragraphs.slice(0, i + 1).join('\n').length > MAX_EXCERPT_LENGTH,
  );
  return paragraphs.slice(0, overflowIndex === -1 ? undefined : overflowIndex).join('\n');
}

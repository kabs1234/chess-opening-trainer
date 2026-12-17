import { describe, expect, it } from 'vitest';
import { buildArticle, buildExcerpt, buildPageTitle } from '../src/wikibooks';

describe('buildPageTitle', () => {
  it('numbers the moves and leaves out check marks', () => {
    expect(buildPageTitle(['e4', 'c5', 'Nf3', 'd6', 'Bb5+'])).toBe(
      'Chess Opening Theory/1. e4/1...c5/2. Nf3/2...d6/3. Bb5',
    );
  });
});

describe('buildArticle', () => {
  it('keeps every paragraph before the theory table, however long', () => {
    const paragraph = 'Black answers in the centre. '.repeat(40).trim();

    expect(buildArticle(`== Move ==\n${paragraph}\n\n${paragraph}\n\n== Theory table ==\n1. e4 e5`)).toBe(
      `${paragraph}\n\n${paragraph}`,
    );
  });
});

describe('buildExcerpt', () => {
  const firstParagraph = 'White develops the bishop to a good square where it controls a valuable diagonal and eyes f7.';

  it('drops headings and stops before the theory table', () => {
    const page = `\n== 3. Bc4 · Italian game ==\n${firstParagraph}\n\n\n== Theory table ==\n1. e4 e5\n\n== References ==\nA book.`;

    expect(buildExcerpt(page)).toBe(firstParagraph);
  });

  it('keeps whole paragraphs within the length limit', () => {
    const longParagraph = 'Black answers in the centre. '.repeat(30).trim();

    expect(buildExcerpt(`${firstParagraph}\n${longParagraph}`)).toBe(firstParagraph);
  });

  it('cuts an oversized first paragraph at the end of a sentence', () => {
    const excerpt = buildExcerpt('Black answers in the centre. '.repeat(60));

    expect(excerpt?.length).toBeLessThanOrEqual(800);
    expect(excerpt?.endsWith('centre.')).toBe(true);
  });

  it('treats a stub as no text', () => {
    expect(buildExcerpt('== 5...d6 ==\nA move.')).toBeUndefined();
  });
});

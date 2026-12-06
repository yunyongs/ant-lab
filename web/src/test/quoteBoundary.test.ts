import { describe, expect, it } from 'vitest';

// Quotes carry a speaker's name; the turn feed, alerts and rankings carry no
// proper noun, so only the review view may import the quote feature.
const sources = import.meta.glob<string>(
  ['../features/**/*.{ts,tsx}', '../pages/*.tsx', '../app/**/*.{ts,tsx}'],
  { query: '?raw', import: 'default', eager: true },
);
const IMPORTS_QUOTE =
  /(?:from|import)\s*\(?\s*['"][^'"]*\/quote(\/[^'"]*)?['"]/;

describe('quote boundary', () => {
  it('only the review view imports the quote feature', () => {
    const files = Object.entries(sources).filter(
      ([file]) =>
        !file.includes('/features/quote/') && !file.includes('.test.'),
    );
    expect(files.length).toBeGreaterThan(50);
    const importers = files
      .filter(([, text]) => IMPORTS_QUOTE.test(text))
      .map(([file]) => file);
    expect(importers).toEqual(['../features/review/ReviewView.tsx']);
  });
});

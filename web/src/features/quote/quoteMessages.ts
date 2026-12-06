import type { Quote } from './queries.ts';

export const QUOTE_HEADING = '명언·일화';
export const QUOTE_SHOW_ALL = '모두 보기';
export const QUOTE_SHOW_ONE = '하나만 보기';

// A quote has no tag; an anecdote is marked as not being evidence.
export const KIND_TAG = {
  QUOTE: null,
  ANECDOTE: '일화 · 증거 아님',
  ARITHMETIC: '산수',
} as const satisfies Record<Quote['kind'], string | null>;

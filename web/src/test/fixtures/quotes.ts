import type { components } from '../../api/schema';

type QuoteListDto = components['schemas']['QuoteListDto'];

// Shaped like docs/api/openapi.yaml; texts are invented stand-ins, not the real cards.
export const quoteListFixture: QuoteListDto = {
  items: [
    {
      id: 'fix-quote',
      kind: 'QUOTE',
      text: '시험용 명언 문장.',
      speaker: '시험 화자',
    },
    {
      id: 'fix-arithmetic',
      kind: 'ARITHMETIC',
      text: '시험용 산수 문장.',
      speaker: null,
    },
    {
      id: 'fix-anecdote',
      kind: 'ANECDOTE',
      text: '시험용 일화 문장.',
      speaker: null,
    },
  ],
};

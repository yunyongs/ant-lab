import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { renderRoute } from '../../test/renderWithProviders.tsx';
import { server } from '../../test/server.ts';
import { serveReview } from '../../test/serveReview.ts';

function quoteSection(): HTMLElement {
  const section = screen
    .getByRole('heading', { level: 2, name: '명언·일화' })
    .closest('section');
  if (section === null) throw new Error('no quote section');
  return section;
}

describe('QuoteCards', () => {
  it('shows one card chosen by the season id and opens the rest on request', async () => {
    serveReview({ id: 7 });
    renderRoute('/seasons/7/review');
    await screen.findByRole('heading', { level: 2, name: '명언·일화' });
    // 7 mod 3 = 1: the second card, the arithmetic one.
    expect(within(quoteSection()).getByText('시험용 산수 문장.')).toBeVisible();
    expect(within(quoteSection()).getByText('산수')).toBeVisible();
    expect(within(quoteSection()).queryByText('시험용 명언 문장.')).toBeNull();

    await userEvent.click(
      within(quoteSection()).getByRole('button', { name: '모두 보기' }),
    );
    const section = quoteSection();
    expect(within(section).getByText('시험용 명언 문장.')).toBeVisible();
    expect(within(section).getByText('시험 화자')).toBeVisible();
    expect(within(section).getByText('일화 · 증거 아님')).toBeVisible();
    expect(
      within(section).getByRole('button', { name: '하나만 보기' }),
    ).toBeVisible();
  });

  it('picks the first card for a season id that is a multiple of the count and shows no tag on a quote', async () => {
    serveReview({ id: 9 });
    renderRoute('/seasons/9/review');
    await screen.findByRole('heading', { level: 2, name: '명언·일화' });
    const section = quoteSection();
    expect(within(section).getByText('시험용 명언 문장.')).toBeVisible();
    expect(within(section).getByText('시험 화자')).toBeVisible();
    expect(within(section).queryByText('산수')).toBeNull();
    expect(within(section).queryByText('일화 · 증거 아님')).toBeNull();
  });

  it('shows no section when the cards cannot be loaded, and the review still renders', async () => {
    serveReview({ id: 7 });
    server.use(
      http.get('*/api/v1/quotes', () =>
        HttpResponse.json({ items: [] }, { status: 200 }),
      ),
    );
    renderRoute('/seasons/7/review');
    await screen.findByRole('heading', { name: '시즌 7 복기' });
    expect(screen.queryByRole('heading', { name: '명언·일화' })).toBeNull();
  });
});

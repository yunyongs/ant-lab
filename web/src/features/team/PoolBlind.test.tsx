import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { blindPoolFixture, poolFixture } from '../../test/fixtures/pool.ts';
import { renderRoute } from '../../test/renderWithProviders.tsx';
import { serveSeason } from '../../test/serve.ts';
import { server } from '../../test/server.ts';
import { BLIND_POOL_HEADER, MASKED_DETAIL_TEXT } from './poolMessages.ts';
import { applyPoolView, parseFilters } from './poolView.ts';

function serveBlind() {
  serveSeason({ nameMode: 'BLIND' });
  server.use(
    http.get('*/api/v1/seasons/:seasonId/pool', () =>
      HttpResponse.json(blindPoolFixture),
    ),
  );
}

describe('blind pool', () => {
  it('shows the header text only for a blind pool', async () => {
    serveBlind();
    renderRoute('/seasons/7');
    const list = await screen.findByRole('region', { name: '종목 풀' });
    expect(within(list).getByText(BLIND_POOL_HEADER)).toBeInTheDocument();
  });

  it('shows no blind header for a real pool', async () => {
    serveSeason({});
    renderRoute('/seasons/7');
    const list = await screen.findByRole('region', { name: '종목 풀' });
    await within(list).findByText('3개');
    expect(within(list).queryByText(BLIND_POOL_HEADER)).toBeNull();
  });

  it('shows the label as the name and the hidden-code line in the detail', async () => {
    serveBlind();
    const user = userEvent.setup();
    renderRoute('/seasons/7');
    const list = await screen.findByRole('region', { name: '종목 풀' });
    await within(list).findByRole('heading', {
      name: '국내 시험 업종 미드필더 A',
    });
    await user.click(
      within(list).getByRole('button', {
        name: '국내 시험 업종 미드필더 A 지표',
      }),
    );
    // One detail line per masked row (the ETF row shows its code).
    expect(within(list).getAllByText(MASKED_DETAIL_TEXT)).toHaveLength(2);
    expect(within(list).queryByText(/FIX-AAA/)).toBeNull();
  });

  it('shows the code of an unmasked asset', async () => {
    serveBlind();
    const user = userEvent.setup();
    renderRoute('/seasons/7');
    const list = await screen.findByRole('region', { name: '종목 풀' });
    await user.click(
      await within(list).findByRole('button', { name: '채권 ETF 다 지표' }),
    );
    expect(within(list).getByText('KR · FIX-CCC')).toBeInTheDocument();
  });

  it('searches by label with ticker null and never matches a code', () => {
    const assets = blindPoolFixture.assets;
    const view = (query: string) =>
      applyPoolView(
        assets,
        parseFilters(new URLSearchParams({ q: query })),
      ).map((a) => a.assetId);
    expect(view('공격수')).toEqual([1000102]);
    expect(view('미드필더 a')).toEqual([1000101]);
    expect(view('FIX-AAA')).toEqual([]);
    expect(view('FIX-CCC')).toEqual([1000103]);
  });

  it('sorts a pool with null tickers', () => {
    const sorted = applyPoolView(
      blindPoolFixture.assets,
      parseFilters(new URLSearchParams({ sort: 'vol-desc' })),
    ).map((a) => a.assetId);
    expect(sorted[0]).toBe(1000102);
    expect(poolFixture.nameMode).toBe('REAL');
  });
});

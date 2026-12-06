import { act, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { poolFixture } from '../test/fixtures/pool.ts';
import { reviewFixture } from '../test/fixtures/review.ts';
import { renderRoute } from '../test/renderWithProviders.tsx';
import { serveBlindSeason } from '../test/serveBlind.ts';
import { serveSeason } from '../test/serve.ts';
import { serveReview } from '../test/serveReview.ts';
import { server } from '../test/server.ts';

// A season screen must never read the season-less pool: it carries the real
// names, codes and ids that a blind season hides.
function countGlobalPool() {
  const hits = { global: 0 };
  server.use(
    http.get('*/api/v1/pool', () => {
      hits.global += 1;
      return HttpResponse.json(poolFixture);
    }),
  );
  return hits;
}

const settleMs = () => new Promise((resolve) => setTimeout(resolve, 50));

describe('blind season screens', () => {
  it('team build: labels, buy buttons and the season-scoped id in the order', async () => {
    const world = serveBlindSeason(7, 1000100, 'A', 0);
    const hits = countGlobalPool();
    const user = userEvent.setup();
    renderRoute('/seasons/7');
    const list = await screen.findByRole('region', { name: '종목 풀' });
    await within(list).findByRole('heading', { name: world.midLabel });
    await user.click(
      within(list).getByRole('button', { name: `${world.fwdLabel} 사기` }),
    );
    const dialog = await screen.findByRole('dialog');
    await user.click(within(dialog).getByRole('button', { name: '1주 매수' }));
    await within(dialog).findByText('체결가');
    expect(world.orders[0]).toMatchObject({ assetId: world.fwdId });
    expect(world.fwdId).toBeGreaterThanOrEqual(1000000);
    expect(hits.global).toBe(0);
  });

  it('trade screen: held label and a buy from the pool carry season ids', async () => {
    const world = serveBlindSeason(7, 1000100, 'A', 3);
    const hits = countGlobalPool();
    const user = userEvent.setup();
    renderRoute('/seasons/7/trade');
    await screen.findByText(world.midLabel, { selector: 'h3, h3 *' });
    await user.click(await screen.findByText('종목 풀에서 새로 사기'));
    await user.click(
      await screen.findByRole('button', { name: `${world.fwdLabel} 사기` }),
    );
    const dialog = await screen.findByRole('dialog');
    await user.click(within(dialog).getByRole('button', { name: '1주 매수' }));
    await within(dialog).findByText('체결가');
    expect(world.orders[0]).toMatchObject({ assetId: world.fwdId });
    expect(hits.global).toBe(0);
  });

  it('turn page: ranking, contribution and the sourced order use labels and season ids', async () => {
    const world = serveBlindSeason(7, 1000100, 'A', 3);
    const hits = countGlobalPool();
    const user = userEvent.setup();
    renderRoute('/seasons/7/turns/3');
    const ranking = await screen.findByRole('region', { name: '순위' });
    await within(ranking).findByText(world.fwdLabel);
    const feed = await screen.findByRole('region', { name: '소식' });
    await user.click(
      await within(feed).findByRole('button', {
        name: `${world.fwdLabel} 매수`,
      }),
    );
    const dialog = await screen.findByRole('dialog');
    await user.click(within(dialog).getByRole('button', { name: '1주 매수' }));
    await within(dialog).findByText('체결가');
    expect(world.orders[0]).toMatchObject({ assetId: world.fwdId });
    expect(
      screen.getAllByText(new RegExp(world.midLabel)).length,
    ).toBeGreaterThan(0);
    await settleMs();
    expect(hits.global).toBe(0);
  });
});

describe('season switches in one client', () => {
  function everyName(): string {
    return [
      document.body.textContent,
      ...screen
        .queryAllByRole('button')
        .map((b) => b.getAttribute('aria-label') ?? ''),
    ].join('\n');
  }

  it('REAL, then BLIND A, then BLIND B never shows a previous season name', async () => {
    serveSeason({});
    const a = serveBlindSeason(8, 1000100, 'A', 0);
    const b = serveBlindSeason(9, 2000100, 'B', 0);
    const { router } = renderRoute('/seasons/7');
    await screen.findByRole('heading', { name: '종목 가' });
    await act(async () => {
      await router.navigate('/seasons/8');
    });
    await screen.findByRole('heading', { name: a.midLabel });
    expect(everyName()).not.toContain('종목 가');
    expect(everyName()).not.toContain('FIX-AAA');
    await act(async () => {
      await router.navigate('/seasons/9');
    });
    await screen.findByRole('heading', { name: b.midLabel });
    expect(everyName()).not.toContain(a.midLabel);
    expect(everyName()).not.toContain(a.fwdLabel);
    expect(
      screen.queryByRole('button', { name: `${a.fwdLabel} 사기` }),
    ).toBeNull();
    expect(b.orders).toEqual([]);
  });

  it('a revealed review, then a running blind season, shows no revealed name', async () => {
    serveReview({
      season: { nameMode: 'BLIND' },
      review: reviewFixture({
        assetReveal: [
          {
            assetId: 1000101,
            label: '국내 시험 업종 미드필더 Z',
            market: 'KR',
            ticker: 'REAL-ZZZ',
            name: '공개된 실제 이름',
            labelPosition: 'MIDFIELDER',
            seasonPosition: 'MIDFIELDER',
          },
        ],
      }),
    });
    const run = serveBlindSeason(8, 1000100, 'A', 0);
    const { router } = renderRoute('/seasons/7/review');
    await screen.findByText(/공개된 실제 이름/);
    await act(async () => {
      await router.navigate('/seasons/8');
    });
    await screen.findByRole('heading', { name: run.midLabel });
    expect(document.body.textContent).not.toContain('공개된 실제 이름');
    expect(document.body.textContent).not.toContain('REAL-ZZZ');
  });
});

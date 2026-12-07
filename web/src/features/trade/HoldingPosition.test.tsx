import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import {
  heldMidfielder,
  holdingsFixture,
} from '../../test/fixtures/holdings.ts';
import { blindPoolFixture, poolFixture } from '../../test/fixtures/pool.ts';
import { pricesFixture } from '../../test/fixtures/prices.ts';
import { renderRoute } from '../../test/renderWithProviders.tsx';
import { serveSeason } from '../../test/serve.ts';
import { server } from '../../test/server.ts';

const TOGGLE = '이름표의 포지션이란';
const MASKED = '국내 시험 업종 미드필더 A';

function serve(blind: boolean) {
  serveSeason(
    blind ? { nameMode: 'BLIND', currentTurnNo: 1 } : { currentTurnNo: 1 },
  );
  server.use(
    http.get('*/api/v1/seasons/:seasonId/pool', () =>
      HttpResponse.json(blind ? blindPoolFixture : poolFixture),
    ),
    http.get('*/api/v1/seasons/7/holdings', () =>
      HttpResponse.json(
        holdingsFixture({
          turnNo: 1,
          holdings: [{ ...heldMidfielder, assetId: blind ? 1000101 : 101 }],
        }),
      ),
    ),
    http.get('*/api/v1/seasons/7/prices', () =>
      HttpResponse.json(pricesFixture(1)),
    ),
  );
}

describe('position wording from a holding', () => {
  it.each(['매수', '매도'])(
    'shows the numbers and the masked tooltip in the %s sheet',
    async (action) => {
      serve(true);
      const user = userEvent.setup();
      renderRoute('/seasons/7/trade');
      const card = await screen.findByRole('button', {
        name: `${MASKED} ${action}`,
      });
      // The open holding card itself carries the numbers and the tooltip.
      expect(
        screen.getAllByText('상승 참여 0.91배 · 하락 참여 0.87배').length,
      ).toBeGreaterThan(0);
      await user.click(card);
      const dialog = await screen.findByRole('dialog', {
        name: action === '매도' ? `${MASKED} 매도` : MASKED,
      });
      expect(
        within(dialog).getByText('상승 참여 0.91배 · 하락 참여 0.87배'),
      ).toBeInTheDocument();
      expect(
        within(dialog).getByText('포지션 ≠ 수익률 순위'),
      ).toBeInTheDocument();
      await user.click(within(dialog).getByRole('button', { name: TOGGLE }));
      const tip = within(dialog).getByText(/시즌 시작일 기준/);
      expect(tip).toBeVisible();
      expect(dialog).not.toHaveTextContent('FIX-AAA');
      expect(dialog).not.toHaveTextContent('종목 가');
    },
  );

  it('shows no tooltip for a real-name holding', async () => {
    serve(false);
    const user = userEvent.setup();
    renderRoute('/seasons/7/trade');
    await user.click(
      await screen.findByRole('button', { name: '종목 가 매수' }),
    );
    const dialog = await screen.findByRole('dialog', { name: '종목 가' });
    expect(
      within(dialog).getByText('상승 참여 0.91배 · 하락 참여 0.87배'),
    ).toBeInTheDocument();
    expect(within(dialog).queryByRole('button', { name: TOGGLE })).toBeNull();
  });
});

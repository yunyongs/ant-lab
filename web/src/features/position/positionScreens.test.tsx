import { screen, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { blindPoolFixture } from '../../test/fixtures/pool.ts';
import { renderRoute } from '../../test/renderWithProviders.tsx';
import { serveSeason } from '../../test/serve.ts';
import { server } from '../../test/server.ts';
import { BLIND_TIP_LABEL } from './positionTexts.ts';
import { POSITION_BLIND_LINE, POSITION_FIXED_TEXT } from './positionTexts.ts';

describe('position wording on the team screen', () => {
  it('shows the fixed sentence and a number line per row in a real pool', async () => {
    serveSeason({});
    renderRoute('/seasons/7');
    const list = await screen.findByRole('region', { name: '종목 풀' });
    expect(await within(list).findByText(POSITION_FIXED_TEXT)).toBeVisible();
    expect(
      within(list).getByText('상승 참여 0.91배 · 하락 참여 0.87배'),
    ).toBeInTheDocument();
    expect(within(list).queryByRole('button', { name: BLIND_TIP_LABEL })).toBe(
      null,
    );
  });

  it('shows the blind line and a tooltip only on masked rows', async () => {
    serveSeason({ nameMode: 'BLIND' });
    server.use(
      http.get('*/api/v1/seasons/:seasonId/pool', () =>
        HttpResponse.json(blindPoolFixture),
      ),
    );
    renderRoute('/seasons/7');
    const list = await screen.findByRole('region', { name: '종목 풀' });
    expect(await within(list).findByText(POSITION_BLIND_LINE)).toBeVisible();
    const masked = blindPoolFixture.assets.filter((a) => a.masked).length;
    expect(
      within(list).getAllByRole('button', { name: BLIND_TIP_LABEL }),
    ).toHaveLength(masked);
    expect(masked).toBeLessThan(blindPoolFixture.assets.length);
  });
});

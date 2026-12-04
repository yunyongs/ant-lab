import { screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { TRAINING_MARKER } from '../app/AppShell.tsx';
import { renderRoute } from '../test/renderWithProviders.tsx';
import { serveSeason } from '../test/serve.ts';
import { serveTurnWorld } from '../test/serveTurns.ts';

describe('training marker', () => {
  it('is fixed text', () => {
    expect(TRAINING_MARKER).toBe('연습 · 가상의 시장');
  });

  it.each([
    ['REAL', '/seasons/7'],
    ['BLIND', '/seasons/7'],
    ['REAL', '/seasons/7/trade'],
    ['BLIND', '/seasons/7/trade'],
    ['BLIND', '/seasons/7/formation'],
    ['BLIND', '/seasons/7/report'],
    ['BLIND', '/seasons/7/review'],
    ['BLIND', '/seasons/7/projection'],
  ] as const)('shows on %s season route %s', async (nameMode, path) => {
    serveSeason({ nameMode, currentTurnNo: 3 });
    renderRoute(path);
    expect(await screen.findByText('연습 · 가상의 시장')).toBeInTheDocument();
  });

  it('shows on a turn route', async () => {
    serveTurnWorld({ current: 4 });
    renderRoute('/seasons/7/turns/2');
    expect(await screen.findByText('연습 · 가상의 시장')).toBeInTheDocument();
  });

  it('is absent outside a season', async () => {
    renderRoute('/');
    await screen.findByRole('navigation', { name: '주 메뉴' });
    expect(screen.queryByText('연습 · 가상의 시장')).toBeNull();
  });
});

import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { problem } from '../test/authHandlers.ts';
import { seasonFixture } from '../test/fixtures/seasons.ts';
import { renderRoute } from '../test/renderWithProviders.tsx';
import { server } from '../test/server.ts';

function captureStart() {
  const bodies: unknown[] = [];
  server.use(
    http.post('*/api/v1/seasons', async ({ request }) => {
      bodies.push(await request.json());
      return HttpResponse.json(seasonFixture({ id: 21 }), { status: 201 });
    }),
  );
  return bodies;
}

describe('NewSeasonPage name mode', () => {
  it('shows both mode texts and the fixed notice', () => {
    renderRoute('/seasons/new');
    expect(screen.getByText('이름 방식')).toBeInTheDocument();
    expect(
      screen.getByText(
        '지금 상장된 종목의 이름과 그 종목의 실제 과거 수익률로 진행합니다.',
      ),
    ).toBeInTheDocument();
    expect(
      screen.getByText(
        '개별 종목의 이름을 가리고 업종과 포지션만 보여 줍니다. 실제 이름은 시즌이 끝나면 복기에서 공개됩니다.',
      ),
    ).toBeInTheDocument();
    expect(
      screen.getByText(
        '과거의 실제 달을 재조합한 가상의 시장입니다. 어떤 종목의 미래도 예측하지 않습니다.',
      ),
    ).toBeInTheDocument();
  });

  it('defaults to the real-name mode and sends it', async () => {
    const bodies = captureStart();
    const user = userEvent.setup();
    renderRoute('/seasons/new');
    expect(screen.getByRole('radio', { name: /실명 시즌/ })).toBeChecked();
    expect(
      screen.getByRole('radio', { name: /블라인드 시즌/ }),
    ).not.toBeChecked();
    expect(
      screen.queryByText(/아직 레이팅과 리더보드에는 넣지 않습니다/),
    ).toBeNull();
    await user.click(screen.getByRole('radio', { name: '-30%' }));
    await user.click(screen.getByRole('button', { name: /^시즌 시작/ }));
    await screen.findByText('연습 · 가상의 시장');
    expect(bodies[0]).toMatchObject({ nameMode: 'REAL' });
  });

  it('sends BLIND when the blind card is chosen and notes the rating', async () => {
    const bodies = captureStart();
    const user = userEvent.setup();
    renderRoute('/seasons/new');
    await user.click(screen.getByRole('radio', { name: /블라인드 시즌/ }));
    expect(
      screen.getByText(
        '블라인드 시즌은 점수를 계산하지만 아직 레이팅과 리더보드에는 넣지 않습니다.',
      ),
    ).toBeInTheDocument();
    await user.click(screen.getByRole('radio', { name: '-30%' }));
    await user.click(screen.getByRole('button', { name: /^시즌 시작/ }));
    await screen.findByText('연습 · 가상의 시장');
    expect(bodies[0]).toMatchObject({ nameMode: 'BLIND' });
  });

  it('shows a neutral text when the server refuses the blind mode', async () => {
    server.use(
      http.post('*/api/v1/seasons', () =>
        problem(422, { code: 'NAME_MODE_NOT_ALLOWED', status: 422 }),
      ),
    );
    const user = userEvent.setup();
    renderRoute('/seasons/new');
    await user.click(screen.getByRole('radio', { name: /블라인드 시즌/ }));
    await user.click(screen.getByRole('radio', { name: '-30%' }));
    await user.click(screen.getByRole('button', { name: /^시즌 시작/ }));
    expect(await screen.findByRole('alert')).toHaveTextContent(
      '블라인드 시즌은 지금 시작할 수 없습니다.',
    );
  });
});

describe('NewSeasonPage name mode keyboard', () => {
  it('moves between the cards with the arrow keys and selects with them', async () => {
    const user = userEvent.setup();
    renderRoute('/seasons/new');
    const real = screen.getByRole('radio', { name: /실명 시즌/ });
    const blind = screen.getByRole('radio', { name: /블라인드 시즌/ });
    real.focus();
    expect(real).toHaveFocus();
    await user.keyboard('{ArrowDown}');
    expect(blind).toHaveFocus();
    expect(blind).toBeChecked();
    await user.keyboard('{ArrowUp}');
    expect(real).toBeChecked();
  });

  it('keeps one tab stop for the group', async () => {
    const user = userEvent.setup();
    renderRoute('/seasons/new');
    const real = screen.getByRole('radio', { name: /실명 시즌/ });
    real.focus();
    await user.tab();
    // The next stop is outside the group, not the second card.
    expect(
      screen.getByRole('radio', { name: /블라인드 시즌/ }),
    ).not.toHaveFocus();
    expect(real).not.toHaveFocus();
  });

  it('selects the focused card with Space', async () => {
    const user = userEvent.setup();
    renderRoute('/seasons/new');
    const blind = screen.getByRole('radio', { name: /블라인드 시즌/ });
    blind.focus();
    await user.keyboard(' ');
    expect(blind).toBeChecked();
  });
});

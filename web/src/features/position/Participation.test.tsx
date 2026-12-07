import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { Participation } from './Participation.tsx';

const TIP =
  '이름표의 포지션은 시즌 시작일 기준 지난 3년의 움직임이다(공격수: 오를 때 더 오름, 빠질 때도 더 빠지기 쉬움 · 수비수: 빠질 때 덜 빠짐). 앞으로의 수익률 순위가 아니며 시즌 동안 바뀌지 않는다.';
const TOGGLE = '이름표의 포지션이란';

describe('Participation', () => {
  it('always shows two fixed decimals', () => {
    render(<Participation up="1.30000000" down="1.10000000" />);
    expect(
      screen.getByText('상승 참여 1.30배 · 하락 참여 1.10배'),
    ).toBeInTheDocument();
  });

  it('rounds a longer value half away from zero at the second decimal', () => {
    render(<Participation up="1.2350" down="0.004" />);
    expect(
      screen.getByText('상승 참여 1.24배 · 하락 참여 0.00배'),
    ).toBeInTheDocument();
  });

  it('shows zero as 0.00', () => {
    render(<Participation up="0" down="0.00000000" />);
    expect(
      screen.getByText('상승 참여 0.00배 · 하락 참여 0.00배'),
    ).toBeInTheDocument();
  });

  it.each([
    [null, '1.10'],
    ['1.30', null],
    [null, null],
    [undefined, '1.10'],
    ['1.30', undefined],
    [undefined, undefined],
    [null, undefined],
  ] as const)('shows no judgement for up=%s down=%s', (up, down) => {
    render(<Participation up={up} down={down} />);
    expect(screen.getByText('참여율 판정 없음')).toBeInTheDocument();
    expect(screen.queryByText(/배/)).toBeNull();
  });

  it('has no tooltip for a real-name asset', () => {
    render(<Participation up="1.42" down="1.18" />);
    expect(screen.queryByRole('button', { name: TOGGLE })).toBeNull();
    expect(screen.queryByText(TIP)).toBeNull();
  });

  it('opens and closes the masked tooltip by click', async () => {
    const user = userEvent.setup();
    render(<Participation up="1.42" down="1.18" masked />);
    expect(
      screen.getByText('상승 참여 1.42배 · 하락 참여 1.18배'),
    ).toBeInTheDocument();
    const toggle = screen.getByRole('button', { name: TOGGLE });
    const tip = screen.getByText(TIP);
    expect(toggle).toHaveAttribute('aria-controls', tip.id);
    expect(toggle).toHaveAttribute('aria-expanded', 'false');
    expect(tip).not.toBeVisible();
    await user.click(toggle);
    expect(toggle).toHaveAttribute('aria-expanded', 'true');
    expect(tip).toBeVisible();
    await user.click(toggle);
    expect(toggle).toHaveAttribute('aria-expanded', 'false');
    expect(tip).not.toBeVisible();
  });

  it.each(['{Enter}', ' '])(
    'toggles the masked tooltip with the key %j',
    async (key) => {
      const user = userEvent.setup();
      render(<Participation up="1.42" down="1.18" masked />);
      const toggle = screen.getByRole('button', { name: TOGGLE });
      await user.tab();
      expect(toggle).toHaveFocus();
      await user.keyboard(key);
      expect(screen.getByText(TIP)).toBeVisible();
      await user.keyboard(key);
      expect(screen.getByText(TIP)).not.toBeVisible();
    },
  );
});

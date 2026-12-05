import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { PositionNote } from './PositionNote.tsx';

describe('PositionNote', () => {
  it('shows the fixed sentence by default', () => {
    render(<PositionNote />);
    expect(
      screen.getByText(
        '포지션은 움직임의 성격이지 기대 수익률이 아니다. 지난 3년 동안 시장이 오르고 내릴 때 이 종목이 어떻게 움직였는지를 나타낸다. 시기에 따라 수비수가 공격수보다 더 많이 벌기도 한다.',
      ),
    ).toBeInTheDocument();
  });

  it('shows the short and the blind forms', () => {
    const { rerender } = render(<PositionNote variant="short" />);
    expect(screen.getByText('포지션 ≠ 수익률 순위')).toBeInTheDocument();
    rerender(<PositionNote variant="blind" />);
    expect(
      screen.getByText(
        '포지션 ≠ 수익률 순위. 시기에 따라 수비수가 더 벌기도 한다.',
      ),
    ).toBeInTheDocument();
  });
});

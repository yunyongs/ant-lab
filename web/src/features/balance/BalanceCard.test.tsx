import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import {
  heldDefender,
  holdingsAfterBuy,
  holdingsFixture,
} from '../../test/fixtures/holdings.ts';
import { BalanceCard } from './BalanceCard.tsx';

const heldFixture = {
  ...holdingsAfterBuy,
  balance: {
    upParticipation: '1.15000000',
    downParticipation: '0.85000000',
    stressMarketReturn: '-0.20000000',
    stressReturn: '-0.17000000',
    unjudgedWeight: '0.00000000',
  },
};

describe('BalanceCard', () => {
  it('shows the weighted participation and the stress line from the server values', () => {
    render(<BalanceCard holdings={heldFixture} />);
    const card = screen.getByRole('region', { name: '공수 균형' });
    expect(card).toHaveTextContent('상승장 참여 1.15배 · 하락장 참여 0.85배');
    expect(card).toHaveTextContent(
      '시장이 -20%일 때 이 팀의 지난 3년 움직임으로는 약 -17.00%',
    );
    expect(card).toHaveTextContent(
      '균형에 정답은 없다. 선언한 위험과 맞는지를 본다. 예측이 아니다.',
    );
    expect(card).not.toHaveTextContent('판정 없는 종목');
  });

  it('says there is no player yet and shows no numbers for an all-cash team', () => {
    render(<BalanceCard holdings={holdingsFixture()} />);
    const card = screen.getByRole('region', { name: '공수 균형' });
    expect(card).toHaveTextContent(
      '아직 선수가 없다. 현금은 오르내림에 참여하지 않는다.',
    );
    expect(card).not.toHaveTextContent('상승장 참여');
    expect(card).not.toHaveTextContent('시장이');
    expect(card).toHaveTextContent('균형에 정답은 없다');
  });

  it('names the weight left out and drops the numbers when no holding is judged', () => {
    render(
      <BalanceCard
        holdings={holdingsFixture({
          holdings: [heldDefender],
          balance: {
            upParticipation: null,
            downParticipation: null,
            stressMarketReturn: '-0.20000000',
            stressReturn: null,
            unjudgedWeight: '0.00313500',
          },
        })}
      />,
    );
    const card = screen.getByRole('region', { name: '공수 균형' });
    expect(card).toHaveTextContent(
      '판정 없는 종목(비중 0.31%)은 계산에서 뺐다',
    );
    expect(card).not.toHaveTextContent('상승장 참여');
    expect(card).not.toHaveTextContent('시장이');
  });

  it('shows both the numbers and the left-out weight when some holdings are judged', () => {
    render(
      <BalanceCard
        holdings={{
          ...heldFixture,
          balance: { ...heldFixture.balance, unjudgedWeight: '0.12000000' },
        }}
      />,
    );
    const card = screen.getByRole('region', { name: '공수 균형' });
    expect(card).toHaveTextContent('상승장 참여 1.15배');
    expect(card).toHaveTextContent(
      '판정 없는 종목(비중 12.00%)은 계산에서 뺐다',
    );
  });

  it('uses no up or down colour class and no good or bad wording', () => {
    const { container } = render(<BalanceCard holdings={heldFixture} />);
    expect(container.innerHTML).not.toMatch(/up|down|good|bad/i);
    expect(container).not.toHaveTextContent(/좋|나쁜|적정|목표 구간/);
  });
});

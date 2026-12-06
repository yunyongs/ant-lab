import { render, screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { reportFixture } from '../../test/fixtures/report.ts';
import { WinSteps } from './WinSteps.tsx';

type Steps = ReturnType<typeof reportFixture>['winSteps'];

function steps(): HTMLElement[] {
  return screen.getAllByRole('listitem');
}

const COMBOS: [boolean, boolean, boolean][] = [];
for (const a of [true, false])
  for (const b of [true, false])
    for (const c of [true, false]) COMBOS.push([a, b, c]);

describe('WinSteps', () => {
  it.each(COMBOS)(
    'shows each verdict as text: survived=%s inflation=%s market=%s',
    (survived, beatInflation, matchedMarket) => {
      const winSteps: Steps = { survived, beatInflation, matchedMarket };
      render(
        <WinSteps report={reportFixture({ winSteps })} abandoned={false} />,
      );
      const [first, second, third] = steps();
      const state = (el: HTMLElement | undefined) =>
        within(el as HTMLElement).getAllByText(/^(달성|미달)$/)[0]?.textContent;
      expect(state(first)).toBe(survived ? '달성' : '미달');
      expect(state(second)).toBe(beatInflation ? '달성' : '미달');
      expect(state(third)).toBe(matchedMarket ? '달성' : '미달');
      expect(second).toHaveTextContent(
        beatInflation
          ? '물가 가정선 102,500,005원 위에서 끝났다'
          : '물가 가정선 102,500,005원 위에서 끝내지 못했다',
      );
      expect(third).toHaveTextContent(
        matchedMarket
          ? '시장 기준선 105,432,100원 이상으로 끝났다'
          : '시장 기준선 105,432,100원 아래에서 끝났다',
      );
    },
  );

  it('names the declared limit when the season stayed inside it', () => {
    const winSteps: Steps = {
      survived: true,
      beatInflation: true,
      matchedMarket: true,
    };
    render(
      <WinSteps
        report={reportFixture({ winSteps, riskBreachTurns: 0 })}
        abandoned={false}
      />,
    );
    expect(steps()[0]).toHaveTextContent(
      '생존 — 선언한 최대 낙폭 -20% 안에 머물렀다',
    );
  });

  it('counts the turns past the limit', () => {
    render(<WinSteps report={reportFixture()} abandoned={false} />);
    expect(steps()[0]).toHaveTextContent(
      '생존 — 선언한 최대 낙폭을 2턴 넘겼다',
    );
  });

  it('says so for an abandoned season', () => {
    render(<WinSteps report={reportFixture()} abandoned />);
    expect(steps()[0]).toHaveTextContent('생존 — 시즌을 포기했다');
  });

  it('shows the S&P 500 challenge line, and hides it when null', () => {
    const { rerender } = render(
      <WinSteps report={reportFixture()} abandoned={false} />,
    );
    expect(
      screen.getByText(
        '도전 목표 S&P 500(원화): 115,000,000원. 전문 펀드 대부분도 15년 동안 이 선을 넘지 못한다. 합격선이 아니다.',
      ),
    ).toBeInTheDocument();
    rerender(
      <WinSteps
        report={reportFixture({ sp500FinalValue: null })}
        abandoned={false}
      />,
    );
    expect(screen.queryByText(/도전 목표/)).toBeNull();
  });

  it('is a statement beside the score: caption, rate note and provisional tag', () => {
    const { rerender } = render(
      <WinSteps report={reportFixture()} abandoned={false} />,
    );
    expect(
      screen.getByRole('heading', { name: '승리의 세 단계' }),
    ).toBeInTheDocument();
    expect(
      screen.getByText('점수와 따로 보여 주는 표시다.'),
    ).toBeInTheDocument();
    expect(
      screen.getByText(
        /해마다 2\.50% 오른다고 가정한 선이며 실제 물가가 아니다/,
      ),
    ).toBeInTheDocument();
    expect(screen.queryByText('잠정')).toBeNull();
    rerender(
      <WinSteps report={reportFixture({ isFinal: false })} abandoned={false} />,
    );
    expect(screen.getByText('잠정')).toBeInTheDocument();
  });

  it('words a tie with the inflation line as not ended above it', () => {
    const winSteps: Steps = {
      survived: true,
      beatInflation: false,
      matchedMarket: true,
    };
    render(
      <WinSteps
        report={reportFixture({
          winSteps,
          finalValue: '102500005',
          inflationFinalValue: '102500005',
        })}
        abandoned={false}
      />,
    );
    expect(steps()[1]).toHaveTextContent(
      '물가 가정선 102,500,005원 위에서 끝내지 못했다',
    );
    expect(steps()[1]).not.toHaveTextContent('아래');
  });
});

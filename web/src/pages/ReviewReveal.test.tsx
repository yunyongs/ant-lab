import { screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { reviewFixture } from '../test/fixtures/review.ts';
import { renderRoute } from '../test/renderWithProviders.tsx';
import { reviewNotFinished409, serveReview } from '../test/serveReview.ts';

const reveal = [
  {
    assetId: 1000101,
    label: '국내 시험 업종 미드필더 A',
    market: 'KR',
    ticker: 'FIX-AAA',
    name: '종목 가',
    labelPosition: 'FORWARD_BREAKOUT',
    seasonPosition: 'MIDFIELDER',
  },
  {
    assetId: 1000102,
    label: '미국 시험 업종 공격수 A',
    market: 'US',
    ticker: 'FIX-BBB',
    name: '종목 나',
    labelPosition: 'FORWARD_TARGET',
    seasonPosition: 'FORWARD_TARGET',
  },
  {
    assetId: 1000103,
    label: '국내 시험 업종 수비수 A',
    market: 'KR',
    ticker: 'FIX-CCC',
    name: '종목 다',
    labelPosition: 'DEFENDER',
    seasonPosition: null,
  },
] as const;

describe('review reveal table', () => {
  it('shows every masked asset above the turn list for a finished blind season', async () => {
    serveReview({
      season: { nameMode: 'BLIND' },
      review: reviewFixture({ assetReveal: [...reveal] }),
    });
    renderRoute('/seasons/7/review');
    const heading = await screen.findByRole('heading', {
      name: '가렸던 이름',
    });
    const section = heading.closest('section') as HTMLElement;
    const items = within(section).getAllByRole('listitem');
    expect(items.map((li) => li.textContent)).toEqual([
      '국내 시험 업종 미드필더 A은(는) 종목 가(국내 · FIX-AAA)였습니다.이름표: 공격수·돌파형 → 이 시즌 실제: 미드필더',
      '미국 시험 업종 공격수 A은(는) 종목 나(미국 · FIX-BBB)였습니다.이 시즌에도 공격수로 움직였다',
      '국내 시험 업종 수비수 A은(는) 종목 다(국내 · FIX-CCC)였습니다.이 시즌 실제: 잴 수 없음(오른 달이나 빠진 달이 부족하다)',
    ]);
    expect(
      within(section).getByText(
        "이름표의 포지션은 시작일 기준 지난 3년, '이 시즌 실제'는 이 시즌의 달로 다시 잰 것이다.",
      ),
    ).toBeInTheDocument();
    expect(
      within(section).getByText('이 시즌에 쓰인 달은 아래 턴 목록에 있습니다.'),
    ).toBeInTheDocument();
    const turns = screen.getByRole('heading', { level: 2, name: '턴별 복기' });
    expect(
      heading.compareDocumentPosition(turns) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
  });

  it('shows nothing for a real-name season (reveal null)', async () => {
    serveReview({ review: reviewFixture({ assetReveal: null }) });
    renderRoute('/seasons/7/review');
    await screen.findByRole('heading', { name: '시즌 7 복기' });
    expect(screen.queryByText('가렸던 이름')).toBeNull();
  });

  it('shows nothing for a real-name season even if reveal data arrives', async () => {
    serveReview({
      season: { nameMode: 'REAL' },
      review: reviewFixture({ assetReveal: [...reveal] }),
    });
    renderRoute('/seasons/7/review');
    await screen.findByRole('heading', { name: '시즌 7 복기' });
    expect(screen.queryByText('가렸던 이름')).toBeNull();
    expect(screen.queryByText(/FIX-AAA/)).toBeNull();
  });

  it('shows nothing for a blind season with an empty reveal list', async () => {
    serveReview({
      season: { nameMode: 'BLIND' },
      review: reviewFixture({ assetReveal: [] }),
    });
    renderRoute('/seasons/7/review');
    await screen.findByRole('heading', { name: '시즌 7 복기' });
    expect(screen.queryByText('가렸던 이름')).toBeNull();
  });

  it('shows nothing before the season is finished', async () => {
    serveReview({
      season: { nameMode: 'BLIND', status: 'IN_PROGRESS', currentTurnNo: 3 },
      review: reviewNotFinished409,
    });
    renderRoute('/seasons/7/review');
    await screen.findAllByText(/복기/);
    expect(screen.queryByText('가렸던 이름')).toBeNull();
    expect(screen.queryByText(/FIX-AAA/)).toBeNull();
  });
});

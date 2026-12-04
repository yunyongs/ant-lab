import { http, HttpResponse } from 'msw';
import { parseWholeNumber } from '../features/format/integer.ts';
import {
  contributionFixture,
  holdingContributionFixture,
} from './fixtures/contribution.ts';
import { feedItem } from './fixtures/feed.ts';
import { heldMidfielder, holdingsFixture } from './fixtures/holdings.ts';
import { orderResultFixture } from './fixtures/orders.ts';
import { poolAssetFixture } from './fixtures/pool.ts';
import { rankingFixture } from './fixtures/ranking.ts';
import { seasonFixture } from './fixtures/seasons.ts';
import { turnResultFixture } from './fixtures/turns.ts';
import { turnSummariesFixture } from './fixtures/turnSummaries.ts';
import { server } from './server.ts';

export interface BlindWorld {
  seasonId: number;
  // Season-scoped ids (1,000,000 or more) of the two masked stocks and the ETF.
  midId: number;
  fwdId: number;
  etfId: number;
  midLabel: string;
  fwdLabel: string;
  orders: unknown[];
}

// A consistent blind season: every response uses the season's own ids and
// labels. `tag` makes the labels differ between seasons.
export function serveBlindSeason(
  seasonId: number,
  idBase: number,
  tag: string,
  turnNo = 3,
): BlindWorld {
  const world: BlindWorld = {
    seasonId,
    midId: idBase + 1,
    fwdId: idBase + 2,
    etfId: idBase + 3,
    midLabel: `국내 시험 업종 미드필더 ${tag}`,
    fwdLabel: `미국 시험 업종 공격수 ${tag}`,
    orders: [],
  };
  const base = `*/api/v1/seasons/${String(seasonId)}`;
  const held = { ...heldMidfielder, assetId: world.midId };
  server.use(
    http.get(base, () =>
      HttpResponse.json(
        seasonFixture({
          id: seasonId,
          nameMode: 'BLIND',
          currentTurnNo: turnNo,
        }),
      ),
    ),
    http.get(`${base}/pool`, () =>
      HttpResponse.json({
        nameMode: 'BLIND',
        assets: [
          poolAssetFixture({
            assetId: world.midId,
            ticker: null,
            name: world.midLabel,
            masked: true,
          }),
          poolAssetFixture({
            assetId: world.fwdId,
            market: 'US',
            ticker: null,
            name: world.fwdLabel,
            systemPosition: 'FORWARD_BREAKOUT',
            masked: true,
          }),
          poolAssetFixture({
            assetId: world.etfId,
            ticker: 'FIX-CCC',
            name: '채권 ETF 다',
            assetType: 'ETF',
            groupId: 2,
            groupName: '시험 채권',
            groupKind: 'ASSET_CLASS',
            systemPosition: 'DEFENDER',
          }),
        ],
      }),
    ),
    http.get(`${base}/holdings`, () =>
      HttpResponse.json(
        holdingsFixture({
          seasonId,
          turnNo,
          holdings: turnNo === 0 ? [] : [held],
        }),
      ),
    ),
    http.get(`${base}/prices`, ({ request }) => {
      const text = new URL(request.url).searchParams.get('turnNo') ?? '0';
      return HttpResponse.json({
        turnNo: parseWholeNumber(text, 1000) ?? 0,
        prices: [
          { assetId: world.midId, price: '187400' },
          { assetId: world.fwdId, price: '52300' },
          { assetId: world.etfId, price: '10450' },
        ],
      });
    }),
    http.get(`${base}/turns`, () =>
      HttpResponse.json(turnSummariesFixture(turnNo)),
    ),
    http.get(`${base}/turns/:turnNo`, ({ params }) =>
      HttpResponse.json(
        turnResultFixture({
          turnNo: parseWholeNumber(String(params.turnNo), 1000) ?? 0,
          feed: [
            feedItem({
              turnNo: parseWholeNumber(String(params.turnNo), 1000) ?? 0,
              seq: 1,
              assetId: world.fwdId,
              body: `${world.fwdLabel}의 이번 달 소식입니다.`,
            }),
          ],
        }),
      ),
    ),
    http.get(`${base}/turns/:turnNo/ranking`, ({ params }) =>
      HttpResponse.json(
        rankingFixture(parseWholeNumber(String(params.turnNo), 1000) ?? 0, {
          gainers: [
            { rank: 1, assetId: world.fwdId, changeRate: '0.12340000' },
            { rank: 2, assetId: world.midId, changeRate: '0.05000000' },
          ],
          losers: [
            { rank: 1, assetId: world.etfId, changeRate: '-0.07250000' },
          ],
          attention: [{ rank: 1, assetId: world.etfId, grade: 3 }],
          risingStreaks: [],
        }),
      ),
    ),
    http.get(`${base}/turns/:turnNo/contribution`, ({ params }) =>
      HttpResponse.json(
        contributionFixture({
          seasonId,
          turnNo: parseWholeNumber(String(params.turnNo), 1000) ?? 0,
          holdings: [holdingContributionFixture({ assetId: world.midId })],
        }),
      ),
    ),
    http.post(`${base}/orders`, async ({ request }) => {
      world.orders.push(await request.json());
      return HttpResponse.json(orderResultFixture({ turnNo }), { status: 201 });
    }),
  );
  return world;
}

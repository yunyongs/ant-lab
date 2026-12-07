import {
  skipToken,
  useMutation,
  useQuery,
  useQueryClient,
} from '@tanstack/react-query';
import { apiClient } from '../../api/client.ts';
import { ProblemError, UnreachableError } from '../../api/problem.ts';
import type { components } from '../../api/schema';
import { invalidateSeasonState } from '../seasons/queries.ts';

export type PoolAsset = components['schemas']['SeasonPoolAssetDto'];
export type Holdings = components['schemas']['HoldingsDto'];
export type Holding = components['schemas']['HoldingDto'];
export type OrderRequest = components['schemas']['PlaceOrderRequest'];
export type OrderResult = components['schemas']['OrderResultDto'];
export type OrderQuote = components['schemas']['OrderQuoteDto'];

export const seasonPoolKey = (id: number) => ['seasonPool', id] as const;
export const pricesKey = (id: number, turnNo: number) =>
  ['prices', id, turnNo] as const;
export const holdingsKey = (id: number) => ['holdings', id] as const;
export const orderQuoteKey = (
  id: number,
  body: OrderRequest | null,
  cashSeen: string,
) => ['orderQuote', id, body, cashSeen] as const;

// The season pool is fixed for the season, so it is fetched once. Season
// screens never read the season-less pool: in a blind season only this list
// resolves the season-scoped ids.
export function useSeasonPool(seasonId: number) {
  return useQuery({
    queryKey: seasonPoolKey(seasonId),
    staleTime: Infinity,
    queryFn: async ({ signal }): Promise<PoolAsset[]> => {
      const { data } = await apiClient.GET('/api/v1/seasons/{seasonId}/pool', {
        params: { path: { seasonId } },
        signal,
      });
      if (!Array.isArray(data?.assets)) throw new UnreachableError();
      return data.assets;
    },
  });
}

export function useHoldings(id: number) {
  return useQuery({
    queryKey: holdingsKey(id),
    queryFn: async ({ signal }): Promise<Holdings> => {
      const { data } = await apiClient.GET(
        '/api/v1/seasons/{seasonId}/holdings',
        {
          params: { path: { seasonId: id } },
          signal,
        },
      );
      if (data === undefined) throw new UnreachableError();
      return data;
    },
  });
}

// The turn is always passed explicitly so the key is exact.
export function usePrices(id: number, turnNo: number) {
  return useQuery({
    queryKey: pricesKey(id, turnNo),
    queryFn: async ({ signal }): Promise<Map<number, string>> => {
      const { data } = await apiClient.GET(
        '/api/v1/seasons/{seasonId}/prices',
        {
          params: { path: { seasonId: id }, query: { turnNo } },
          signal,
        },
      );
      if (!Array.isArray(data?.prices)) throw new UnreachableError();
      return new Map(data.prices.map((p) => [p.assetId, p.price]));
    },
  });
}

// No retries: an order must never be sent twice by the client.
// Season state is refreshed here, not in a per-call callback: those are
// skipped once the sheet that called `mutate` has unmounted.
export function usePlaceOrder(id: number) {
  const queryClient = useQueryClient();
  return useMutation({
    retry: false,
    mutationFn: async (body: OrderRequest): Promise<OrderResult> => {
      const { data } = await apiClient.POST(
        '/api/v1/seasons/{seasonId}/orders',
        {
          params: { path: { seasonId: id } },
          body,
        },
      );
      if (data === undefined) throw new UnreachableError();
      return data;
    },
    onSuccess: () => {
      void invalidateSeasonState(queryClient, id);
    },
    onError: (error) => {
      if (!(error instanceof ProblemError)) {
        // No readable answer: the server may have committed the order.
        void invalidateSeasonState(queryClient, id);
      } else if (
        error.code === 'INSUFFICIENT_HOLDING' ||
        error.code === 'POSITION_CONFLICT'
      ) {
        // The list the player acted on was stale.
        void queryClient.invalidateQueries({ queryKey: holdingsKey(id) });
      }
    },
  });
}

export const QUOTE_DELAY_MS = 300;

// The quote is advisory and writes nothing. It is never retried, and it is
// dropped as soon as no sheet shows it, so every re-quote asks the server.
// `cashSeen` is not sent: it only makes a new answer due when the cash on
// screen changes.
export function useOrderQuote(
  id: number,
  body: OrderRequest | null,
  cashSeen: string,
) {
  return useQuery({
    queryKey: orderQuoteKey(id, body, cashSeen),
    retry: false,
    gcTime: 0,
    queryFn:
      body === null
        ? skipToken
        : async ({ signal }): Promise<OrderQuote> => {
            const { data } = await apiClient.POST(
              '/api/v1/seasons/{seasonId}/orders/quote',
              {
                params: { path: { seasonId: id } },
                body,
                signal,
              },
            );
            if (data === undefined) throw new UnreachableError();
            return data;
          },
  });
}

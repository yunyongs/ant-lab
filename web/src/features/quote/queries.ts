import { useQuery } from '@tanstack/react-query';
import { apiClient } from '../../api/client.ts';
import { UnreachableError } from '../../api/problem.ts';
import type { components } from '../../api/schema';

export type Quote = components['schemas']['QuoteDto'];

export const quotesKey = ['quotes'] as const;

// The cards come from a static file on the server, so one answer is kept.
export function useQuotes() {
  return useQuery({
    queryKey: quotesKey,
    staleTime: Infinity,
    queryFn: async ({ signal }): Promise<Quote[]> => {
      const { data } = await apiClient.GET('/api/v1/quotes', { signal });
      if (data === undefined) throw new UnreachableError();
      return data.items;
    },
  });
}

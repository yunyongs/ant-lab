import { screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { seasonFixture } from '../../test/fixtures/seasons.ts';
import { renderWithProviders } from '../../test/renderWithProviders.tsx';
import { SeasonSummary } from './SeasonSummary.tsx';

describe('season summary name mode tag', () => {
  it('shows the tag for a blind season only', () => {
    const blind = renderWithProviders(
      <SeasonSummary season={seasonFixture({ nameMode: 'BLIND' })} />,
    );
    expect(screen.getByText('블라인드')).toBeInTheDocument();
    blind.unmount();
    renderWithProviders(
      <SeasonSummary season={seasonFixture({ nameMode: 'REAL' })} />,
    );
    expect(screen.queryByText('블라인드')).toBeNull();
  });
});

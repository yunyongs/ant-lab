import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { DeepLoss } from './DeepLoss.tsx';

describe('DeepLoss', () => {
  it('shows the turn and the recovery arithmetic', () => {
    render(<DeepLoss turnNo={7} />);
    expect(screen.getByRole('note')).toHaveTextContent(
      '깊은 손실 — 7턴에 고점 대비 -50%에 닿거나 더 깊어졌다. -50%에서 본전까지는 +100%가 필요하다.',
    );
  });

  it('renders nothing when the season never got there', () => {
    const { container } = render(<DeepLoss turnNo={null} />);
    expect(container).toBeEmptyDOMElement();
  });
});

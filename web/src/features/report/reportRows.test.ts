import { describe, expect, it } from 'vitest';
import { reportFixture } from '../../test/fixtures/report.ts';
import { GROUPS, SHOWN_KEYS } from './reportRows.ts';

describe('reportRows', () => {
  it('shows exactly the contract keys, none twice', () => {
    const contract = Object.keys(reportFixture()).sort();
    expect(contract.length).toBeGreaterThan(0);
    expect([...SHOWN_KEYS].sort()).toEqual(contract);
  });

  it.each([
    ['1.00000000', '+100.00% (최대 낙폭 -8.76%에서 본전까지)'],
    ['0.25000000', '+25.00% (최대 낙폭 -8.76%에서 본전까지)'],
    ['0.00000000', '0.00% (최대 낙폭 -8.76%에서 본전까지)'],
    [null, '해당 없음 (낙폭이 -100%라 계산하지 않습니다)'],
  ])('formats recoveryNeeded %s', (recoveryNeeded, expected) => {
    const row = GROUPS.flatMap((g) => g.rows).find(
      (r) => r.label === '회복에 필요한 수익률',
    );
    expect(row?.value(reportFixture({ recoveryNeeded }))).toBe(expected);
  });
});

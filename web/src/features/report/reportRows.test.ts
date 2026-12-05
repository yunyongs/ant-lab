import { describe, expect, it } from 'vitest';
import { reportFixture } from '../../test/fixtures/report.ts';
import { SHOWN_KEYS } from './reportRows.ts';

// INT-04 display fields the report screen does not show yet (INT-04-06 removes this list).
const NOT_SHOWN_YET = new Set([
  'inflationAnnualRate',
  'inflationFinalValue',
  'sp500FinalValue',
  'winSteps',
  'deepLossTurnNo',
  'recoveryNeeded',
]);

describe('reportRows', () => {
  it('shows exactly the contract keys, none twice', () => {
    const contract = Object.keys(reportFixture())
      .filter((key) => !NOT_SHOWN_YET.has(key))
      .sort();
    expect(contract.length).toBeGreaterThan(0);
    expect([...SHOWN_KEYS].sort()).toEqual(contract);
  });
});

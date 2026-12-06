import { Change } from '../format/Change.tsx';
import { decimalSign } from '../format/derive.ts';
import { formatWon } from '../format/money.ts';
import { ratioToPercent } from '../format/ratio.ts';
import type { TurnSummary } from './queries.ts';
import { DRAWDOWN_ALL_ZERO, TABLE_CAPTION } from './valueLineMessages.ts';
import styles from './ValueLine.module.css';

const WHOLE_WON = /^\d+$/;

// The text record of the chart: every cell is formatted from the server string.
// A drawdown column of zeros is replaced by one sentence.
function allWhole(
  items: readonly TurnSummary[],
  pick: (item: TurnSummary) => string | null | undefined,
): boolean {
  return items.every((item) => {
    const value = pick(item);
    return value !== null && value !== undefined && WHOLE_WON.test(value);
  });
}

export function ValueTable({ items }: { items: readonly TurnSummary[] }) {
  const showDrawdown = items.some((item) => decimalSign(item.drawdown) !== 0);
  const showBenchmark = allWhole(items, (item) => item.benchmarkValue);
  const showInflation = allWhole(items, (item) => item.inflationValue);
  const showSp500 = allWhole(items, (item) => item.sp500Value);
  return (
    <>
      <table className={styles.table}>
        <caption className={styles.caption}>{TABLE_CAPTION}</caption>
        <thead>
          <tr>
            <th scope="col">턴</th>
            <th scope="col">총 평가액</th>
            {showBenchmark && (
              <th scope="col" className={styles.benchmarkColumn}>
                시장 기준선
              </th>
            )}
            {showInflation && (
              <th scope="col" className={styles.benchmarkColumn}>
                물가 가정선
              </th>
            )}
            {showSp500 && (
              <th scope="col" className={styles.benchmarkColumn}>
                S&P 500
              </th>
            )}
            <th scope="col">그 턴 수익률</th>
            {showDrawdown && <th scope="col">누적 낙폭</th>}
          </tr>
        </thead>
        <tbody>
          {items.map((item) => (
            <tr key={item.turnNo}>
              <th scope="row">{`${String(item.turnNo)}턴`}</th>
              <td className={styles.numberCell}>
                {formatWon(item.totalValue)}
                {showBenchmark && (
                  <span className={styles.benchmarkLine}>
                    기준선 {formatWon(item.benchmarkValue ?? '')}
                  </span>
                )}
                {showInflation && (
                  <span className={styles.benchmarkLine}>
                    물가 가정선 {formatWon(item.inflationValue)}
                  </span>
                )}
                {showSp500 && (
                  <span className={styles.benchmarkLine}>
                    S&P 500 {formatWon(item.sp500Value ?? '')}
                  </span>
                )}
              </td>
              {showBenchmark && (
                <td
                  className={`${styles.benchmarkColumn} ${styles.numberCell}`}
                >
                  {formatWon(item.benchmarkValue ?? '')}
                </td>
              )}
              {showInflation && (
                <td
                  className={`${styles.benchmarkColumn} ${styles.numberCell}`}
                >
                  {formatWon(item.inflationValue)}
                </td>
              )}
              {showSp500 && (
                <td
                  className={`${styles.benchmarkColumn} ${styles.numberCell}`}
                >
                  {formatWon(item.sp500Value ?? '')}
                </td>
              )}
              <td className={styles.numberCell}>
                <Change value={item.periodReturn} kind="percent" />
              </td>
              {showDrawdown && (
                <td className={styles.numberCell}>
                  {ratioToPercent(item.drawdown)}
                </td>
              )}
            </tr>
          ))}
        </tbody>
      </table>
      {!showDrawdown && <p className={styles.note}>{DRAWDOWN_ALL_ZERO}</p>}
    </>
  );
}

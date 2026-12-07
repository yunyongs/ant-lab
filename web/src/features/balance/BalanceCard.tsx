import type { Holdings } from '../team/queries.ts';
import {
  BALANCE_CAPTION,
  BALANCE_EMPTY,
  BALANCE_TITLE,
  hasWeight,
  participationText,
  stressText,
  unjudgedText,
} from './balanceMessages.ts';
import styles from './Balance.module.css';

// Every number is the server's (2 decimals of precision, so a blind season
// stays masked); neutral colours and no target zone on purpose.
export function BalanceCard({ holdings }: { holdings: Holdings }) {
  const { balance } = holdings;
  const empty = holdings.holdings.length === 0;
  const { upParticipation, downParticipation, stressReturn } = balance;
  const judged =
    upParticipation !== null &&
    upParticipation !== undefined &&
    downParticipation !== null &&
    downParticipation !== undefined;
  return (
    <section className={styles.card} aria-label={BALANCE_TITLE}>
      <h3 className={styles.heading}>{BALANCE_TITLE}</h3>
      {empty ? (
        <p className={styles.line}>{BALANCE_EMPTY}</p>
      ) : (
        <>
          {judged && (
            <p className={styles.line}>
              {participationText(upParticipation, downParticipation)}
            </p>
          )}
          {judged && stressReturn !== null && stressReturn !== undefined && (
            <p className={styles.line}>
              {stressText(balance.stressMarketReturn, stressReturn)}
            </p>
          )}
          {hasWeight(balance.unjudgedWeight) && (
            <p className={styles.note}>
              {unjudgedText(balance.unjudgedWeight)}
            </p>
          )}
        </>
      )}
      <p className={styles.note}>{BALANCE_CAPTION}</p>
    </section>
  );
}

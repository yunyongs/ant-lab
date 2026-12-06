import type { Report } from '../report/queries.ts';
import {
  ABANDONED_TEXT,
  breachedText,
  inflationNote,
  inflationText,
  marketText,
  sp500Text,
  STEP_MET,
  STEP_MISSED,
  survivedText,
  WIN_CAPTION,
  WIN_PROVISIONAL,
  WIN_TITLE,
} from './winMessages.ts';
import styles from './Win.module.css';

function Step({ met, text }: { met: boolean; text: string }) {
  return (
    <li className={styles.step}>
      <span className={styles.state}>{met ? STEP_MET : STEP_MISSED}</span>
      <span>{text}</span>
    </li>
  );
}

function survivalText(report: Report, abandoned: boolean): string {
  if (abandoned) return ABANDONED_TEXT;
  return report.winSteps.survived
    ? survivedText(report.riskLimit)
    : breachedText(report.riskBreachTurns);
}

// Every verdict comes from the server's winSteps; nothing is compared here.
export function WinSteps({
  report,
  abandoned,
}: {
  report: Report;
  abandoned: boolean;
}) {
  const { winSteps } = report;
  return (
    <section className={styles.card} aria-labelledby="win-steps">
      <h2 id="win-steps" className={styles.heading}>
        {WIN_TITLE}
        {!report.isFinal && (
          <span className={styles.provisional}>{WIN_PROVISIONAL}</span>
        )}
      </h2>
      <p className={styles.caption}>{WIN_CAPTION}</p>
      <ul className={styles.steps}>
        <Step met={winSteps.survived} text={survivalText(report, abandoned)} />
        <Step
          met={winSteps.beatInflation}
          text={inflationText(
            winSteps.beatInflation,
            report.inflationFinalValue,
          )}
        />
        <Step
          met={winSteps.matchedMarket}
          text={marketText(winSteps.matchedMarket, report.baselineFinalValue)}
        />
      </ul>
      {report.sp500FinalValue !== null && (
        <p className={styles.note}>{sp500Text(report.sp500FinalValue)}</p>
      )}
      <p className={styles.note}>{inflationNote(report.inflationAnnualRate)}</p>
    </section>
  );
}

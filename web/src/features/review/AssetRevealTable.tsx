import { marketLabel } from '../team/poolView.ts';
import type { Review } from './queries.ts';
import {
  REVEAL_FOOTER,
  REVEAL_HEADING,
  REVEAL_POSITION_FOOTER,
  revealPositionLine,
  revealRow,
} from './revealMessages.ts';
import styles from './Review.module.css';

// The server sends assetReveal only for a finished blind season; the view
// adds no rule of its own beyond showing what it was given.
export function AssetRevealTable({
  reveal,
}: {
  reveal: Review['assetReveal'];
}) {
  if (reveal === null || reveal.length === 0) return null;
  return (
    <section className={styles.card} aria-labelledby="review-reveal">
      <h2 id="review-reveal" className={styles.cardHeading}>
        {REVEAL_HEADING}
      </h2>
      <ul className={styles.revealList}>
        {reveal.map((item) => (
          <li key={item.assetId}>
            <span>
              {revealRow(
                item.label,
                item.name,
                marketLabel[item.market],
                item.ticker,
              )}
            </span>
            <span className={styles.note}>
              {revealPositionLine(item.labelPosition, item.seasonPosition)}
            </span>
          </li>
        ))}
      </ul>
      <p className={styles.note}>{REVEAL_POSITION_FOOTER}</p>
      <p className={styles.note}>{REVEAL_FOOTER}</p>
    </section>
  );
}

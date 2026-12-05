import { useId, useState } from 'react';
import { formatDecimalFixed } from '../format/decimal.ts';
import {
  BLIND_TIP_LABEL,
  BLIND_TIP_TEXT,
  NO_PARTICIPATION_TEXT,
} from './positionTexts.ts';
import styles from './Position.module.css';

// The two participation numbers as one line. A masked asset (blind season)
// also gets a tap-to-open explanation of what the label position means; the
// values are the server's, already rounded for a masked asset.
export function Participation({
  up,
  down,
  masked = false,
}: {
  up: string | null | undefined;
  down: string | null | undefined;
  masked?: boolean;
}) {
  const [open, setOpen] = useState(false);
  const tipId = useId();
  const judged = typeof up === 'string' && typeof down === 'string';
  return (
    <div className={styles.participation}>
      <p className={styles.numbers}>
        {judged
          ? `상승 참여 ${formatDecimalFixed(up, 2)}배 · 하락 참여 ${formatDecimalFixed(down, 2)}배`
          : NO_PARTICIPATION_TEXT}
        {masked && (
          <button
            type="button"
            className={styles.tipButton}
            aria-label={BLIND_TIP_LABEL}
            aria-expanded={open}
            aria-controls={tipId}
            onClick={() => {
              setOpen((value) => !value);
            }}
          >
            ?
          </button>
        )}
      </p>
      {masked && (
        <p id={tipId} className={styles.tip} hidden={!open}>
          {BLIND_TIP_TEXT}
        </p>
      )}
    </div>
  );
}

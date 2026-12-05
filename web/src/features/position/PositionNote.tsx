import {
  POSITION_BLIND_LINE,
  POSITION_FIXED_TEXT,
  POSITION_SHORT_TEXT,
} from './positionTexts.ts';
import styles from './Position.module.css';

const TEXT = {
  full: POSITION_FIXED_TEXT,
  short: POSITION_SHORT_TEXT,
  blind: POSITION_BLIND_LINE,
} as const;

// The fixed sentence on what a position means, in three lengths.
export function PositionNote({
  variant = 'full',
}: {
  variant?: keyof typeof TEXT;
}) {
  return <p className={styles.note}>{TEXT[variant]}</p>;
}

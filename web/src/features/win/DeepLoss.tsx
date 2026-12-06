import { deepLossText } from './winMessages.ts';
import styles from './Win.module.css';

export function DeepLoss({ turnNo }: { turnNo: number | null }) {
  if (turnNo === null) return null;
  return (
    <p className={styles.deep} role="note">
      {deepLossText(turnNo)}
    </p>
  );
}

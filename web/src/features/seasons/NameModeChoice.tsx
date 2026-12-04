import {
  BLIND_MODE_NOTE,
  NAME_MODE_CHOICES,
  NAME_MODE_TITLE,
  TRAINING_NOTICE,
  type NameMode,
} from './nameModeTexts.ts';
import styles from './NameModeChoice.module.css';

export function NameModeChoice({
  value,
  onChange,
}: {
  value: NameMode;
  onChange: (mode: NameMode) => void;
}) {
  return (
    <fieldset className={styles.fieldset}>
      <legend className={styles.legend}>{NAME_MODE_TITLE}</legend>
      <div className={styles.cards}>
        {NAME_MODE_CHOICES.map((choice) => (
          <label key={choice.value} className={styles.card}>
            <input
              type="radio"
              name="nameMode"
              value={choice.value}
              checked={value === choice.value}
              onChange={() => {
                onChange(choice.value);
              }}
            />
            <span className={styles.title}>{choice.title}</span>
            <span className={styles.text}>{choice.text}</span>
          </label>
        ))}
      </div>
      {value === 'BLIND' && <p className={styles.hint}>{BLIND_MODE_NOTE}</p>}
      <p className={styles.hint}>{TRAINING_NOTICE}</p>
    </fieldset>
  );
}

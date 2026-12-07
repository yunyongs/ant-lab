import { useState } from 'react';
import { useQuotes, type Quote } from './queries.ts';
import {
  KIND_TAG,
  QUOTE_HEADING,
  QUOTE_SHOW_ALL,
  QUOTE_SHOW_ONE,
} from './quoteMessages.ts';
import styles from './Quote.module.css';

function QuoteCard({ quote }: { quote: Quote }) {
  const tag = KIND_TAG[quote.kind];
  return (
    <figure className={styles.card}>
      {tag !== null && <span className={styles.tag}>{tag}</span>}
      <blockquote className={styles.text}>{quote.text}</blockquote>
      {quote.speaker !== null && quote.speaker !== undefined && (
        <figcaption className={styles.speaker}>{quote.speaker}</figcaption>
      )}
    </figure>
  );
}

// Review page only. One card is chosen by the season id so the pick is stable
// across visits; "모두 보기" opens the rest. A failed or empty answer shows
// nothing: the cards decorate the review and never block it.
export function QuoteCards({ seasonId }: { seasonId: number }) {
  const quotes = useQuotes();
  const [all, setAll] = useState(false);
  const items = quotes.data;
  if (items === undefined || items.length === 0) return null;
  const picked = items[seasonId % items.length];
  return (
    <section className={styles.section} aria-labelledby="review-quotes">
      <h2 id="review-quotes" className={styles.heading}>
        {QUOTE_HEADING}
      </h2>
      {all ? (
        items.map((quote) => <QuoteCard key={quote.id} quote={quote} />)
      ) : picked !== undefined ? (
        <QuoteCard quote={picked} />
      ) : null}
      {items.length > 1 && (
        <button
          type="button"
          className={styles.toggle}
          aria-expanded={all}
          onClick={() => {
            setAll((value) => !value);
          }}
        >
          {all ? QUOTE_SHOW_ONE : QUOTE_SHOW_ALL}
        </button>
      )}
    </section>
  );
}

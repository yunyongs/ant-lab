import { ProblemError } from '../../api/problem.ts';
import { useSeasonPool } from '../team/queries.ts';
import type { ApiStatus as ApiStatusValue } from './fetchApiStatus.ts';
import { useApiStatus } from './useApiStatus.ts';
import styles from './ApiStatus.module.css';

export function ApiStatus({ compact = false }: { compact?: boolean }) {
  const { data, isPending } = useApiStatus();
  return <ApiStatusView data={data} isPending={isPending} compact={compact} />;
}

// On a season screen the status comes from the season pool that the screen
// already needs: the season-less pool carries real names and codes, which a
// blind season must never download.
export function SeasonApiStatus({
  seasonId,
  compact = false,
}: {
  seasonId: number;
  compact?: boolean;
}) {
  const pool = useSeasonPool(seasonId);
  let data: ApiStatusValue | undefined;
  if (pool.isSuccess) {
    data = { kind: 'connected', assetCount: pool.data.length };
  } else if (pool.isError) {
    data =
      pool.error instanceof ProblemError
        ? { kind: 'apiError', code: pool.error.code }
        : { kind: 'unreachable' };
  }
  return (
    <ApiStatusView data={data} isPending={pool.isPending} compact={compact} />
  );
}

function ApiStatusView({
  data,
  isPending,
  compact,
}: {
  data: ApiStatusValue | undefined;
  isPending: boolean;
  compact: boolean;
}) {
  let text = 'API에 연결할 수 없습니다';
  let short = '✕ 연결 불가';
  let tone = styles.bad;
  if (isPending) {
    text = 'API 연결 확인 중…';
    short = '… 확인 중';
    tone = styles.pending;
  } else if (data?.kind === 'connected') {
    text = `API 연결됨 · 종목 ${data.assetCount.toString()}개`;
    short = '✓ 연결됨';
    tone = styles.ok;
  } else if (data?.kind === 'apiError') {
    text = `API 연결됨 · 응답 오류 ${data.code}`;
    short = '! 응답 오류';
    tone = styles.warn;
  }
  if (compact) {
    return (
      <p role="status" className={`${styles.compact} ${tone}`} title={text}>
        <span className={styles.dot} aria-hidden="true" />
        <span className={styles.shortText} aria-hidden="true">
          {short}
        </span>
        <span className={styles.srOnly}>{text}</span>
      </p>
    );
  }
  return (
    <p role="status" className={`${styles.status} ${tone}`}>
      {text}
    </p>
  );
}

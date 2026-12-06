import { formatWon } from '../format/money.ts';
import { ratioToPercent, ratioToPercentTrimmed } from '../format/ratio.ts';

export const WIN_TITLE = '승리의 세 단계';
export const WIN_CAPTION = '점수와 따로 보여 주는 표시다.';
export const WIN_PROVISIONAL = '잠정';
export const STEP_MET = '달성';
export const STEP_MISSED = '미달';

export const survivedText = (riskLimit: string) =>
  `생존 — 선언한 최대 낙폭 ${ratioToPercentTrimmed(riskLimit)} 안에 머물렀다`;
export const breachedText = (turns: number) =>
  `생존 — 선언한 최대 낙폭을 ${String(turns)}턴 넘겼다`;
export const ABANDONED_TEXT = '생존 — 시즌을 포기했다';

export const inflationText = (met: boolean, value: string) =>
  `물가 — 물가 가정선 ${formatWon(value)} ${met ? '위에서 끝났다' : '위에서 끝내지 못했다'}`;
export const marketText = (met: boolean, value: string) =>
  `시장 — 시장 기준선 ${formatWon(value)} ${met ? '이상으로 끝났다' : '아래에서 끝났다'}`;

export const sp500Text = (value: string) =>
  `도전 목표 S&P 500(원화): ${formatWon(value)}. 전문 펀드 대부분도 15년 동안 이 선을 넘지 못한다. 합격선이 아니다.`;

export const inflationNote = (rate: string) =>
  `물가 가정선은 해마다 ${ratioToPercent(rate)} 오른다고 가정한 선이며 실제 물가가 아니다.`;

export const deepLossText = (turnNo: number) =>
  `깊은 손실 — ${String(turnNo)}턴에 고점 대비 -50%에 닿거나 더 깊어졌다. -50%에서 본전까지는 +100%가 필요하다.`;

export const RECOVERY_LABEL = '회복에 필요한 수익률';
export const RECOVERY_NULL_REASON = '낙폭이 -100%라 계산하지 않습니다';
export const recoveryText = (percent: string, drawdown: string) =>
  `${percent} (최대 낙폭 ${drawdown}에서 본전까지)`;

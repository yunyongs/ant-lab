import { formatDecimalFixed } from '../format/decimal.ts';
import { ratioToPercent, ratioToPercentTrimmed } from '../format/ratio.ts';

export const BALANCE_TITLE = '공수 균형';
export const BALANCE_CAPTION =
  '균형에 정답은 없다. 선언한 위험과 맞는지를 본다. 예측이 아니다.';
export const BALANCE_EMPTY =
  '아직 선수가 없다. 현금은 오르내림에 참여하지 않는다.';

export const participationText = (up: string, down: string) =>
  `상승장 참여 ${formatDecimalFixed(up, 2)}배 · 하락장 참여 ${formatDecimalFixed(down, 2)}배`;

export const stressText = (market: string, stress: string) =>
  `시장이 ${ratioToPercentTrimmed(market)}일 때 이 팀의 지난 3년 움직임으로는 약 ${ratioToPercent(stress)}`;

export const unjudgedText = (weight: string) =>
  `판정 없는 종목(비중 ${ratioToPercent(weight)})은 계산에서 뺐다`;

// "0.00000000" has no digit 1-9: no weight to report.
export const hasWeight = (weight: string) => /[1-9]/.test(weight);

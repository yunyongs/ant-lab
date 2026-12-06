import { positionLabel, type Position } from '../seasons/labels.ts';

export const REVEAL_HEADING = '가렸던 이름';
export const REVEAL_FOOTER = '이 시즌에 쓰인 달은 아래 턴 목록에 있습니다.';
export const REVEAL_POSITION_FOOTER =
  "이름표의 포지션은 시작일 기준 지난 3년, '이 시즌 실제'는 이 시즌의 달로 다시 잰 것이다.";
export const SEASON_POSITION_UNMEASURABLE =
  '이 시즌 실제: 잴 수 없음(오른 달이나 빠진 달이 부족하다)';

export function revealRow(
  label: string,
  name: string,
  market: string,
  ticker: string,
): string {
  return `${label}은(는) ${name}(${market} · ${ticker})였습니다.`;
}

// The four family names all end in a vowel, so the particle is always "로".
function familyLabel(position: Position): string {
  switch (position) {
    case 'GOALKEEPER':
      return positionLabel.GOALKEEPER;
    case 'DEFENDER':
      return positionLabel.DEFENDER;
    case 'MIDFIELDER':
      return positionLabel.MIDFIELDER;
    default:
      return '공격수';
  }
}

export function revealPositionLine(
  labelPosition: Position,
  seasonPosition: Position | null,
): string {
  if (seasonPosition === null) return SEASON_POSITION_UNMEASURABLE;
  if (seasonPosition === labelPosition) {
    return `이 시즌에도 ${familyLabel(seasonPosition)}로 움직였다`;
  }
  return `이름표: ${positionLabel[labelPosition]} → 이 시즌 실제: ${positionLabel[seasonPosition]}`;
}

export const REVEAL_HEADING = '가렸던 이름';
export const REVEAL_FOOTER = '이 시즌에 쓰인 달은 아래 턴 목록에 있습니다.';

export function revealRow(
  label: string,
  name: string,
  market: string,
  ticker: string,
): string {
  return `${label}은(는) ${name}(${market} · ${ticker})였습니다.`;
}

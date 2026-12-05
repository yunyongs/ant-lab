package antlab.season;

import antlab.common.exposure.ExposedFrom;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.math.BigDecimal;

/** One point of the in-season value line: the turn number and its numbers. No date, month block or feed. */
@Schema(description = "One turn of the value line, turn number, total valuation, cumulative drawdown, period return, "
        + "market benchmark value, inflation line and S&P 500 line. No date or month block / 가치 곡선의 한 턴, 턴 번호, 총 평가액, 누적 낙폭, 기간 수익률, 시장 기준선 평가액, 물가 가정선, S&P 500 선. 날짜·월 블록 없음")
public record TurnSummaryDto(
        @ExposedFrom("turn.turn_no")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Turn number (0 = the start) / 턴 번호(0 = 시작)")
        Integer turnNo,
        @ExposedFrom({"turn.total_value", "season.initial_cash"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Total valuation, whole KRW (turn 0 = initial "
                + "capital) / 총 평가액, 원 단위 정수(0턴 = 초기 자금)")
        BigDecimal totalValue,
        @ExposedFrom("turn.drawdown")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Cumulative drawdown (0 or less), 8 decimal "
                + "places; 0 at turn 0 / 누적 낙폭(0 이하), 소수 8자리. 0턴은 0")
        BigDecimal drawdown,
        @ExposedFrom({"turn.total_value", "season.initial_cash"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Period return = change ÷ previous total "
                + "valuation, 8 decimal places; 0 at turn 0 / 기간 수익률 = 변화 ÷ 직전 총 평가액, 소수 8자리. 0턴은 0")
        BigDecimal periodReturn,
        @ExposedFrom({"turn_price.price", "season.initial_cash", "season.fee_rate_kr", "season.fee_rate_us",
                "season.fx_spread_rate"})
        @Schema(requiredMode = RequiredMode.REQUIRED, nullable = true,
                description = "Market benchmark valuation at this turn (the market index proxies bought at turn 0 and "
                        + "held, same initial capital and fees), whole KRW; initial capital at turn 0. Equals "
                        + "benchmark.value of the turn contribution. Null on every item when the benchmark cannot be "
                        + "computed for the season / 이 턴의 시장 기준선 평가액(시장 지수 대용 종목을 0턴에 사서 보유, 같은 초기 자금과 "
                        + "수수료), 원 단위 정수. 0턴은 초기 자금. 턴 기여의 benchmark.value 와 같다. 시즌의 기준선을 계산할 수 "
                        + "없으면 모든 항목에서 null")
        BigDecimal benchmarkValue,
        @ExposedFrom({"season.initial_cash", "turn.turn_no"})
        @Schema(requiredMode = RequiredMode.REQUIRED,
                description = "Inflation reference line at this turn: initial capital grown by a flat assumed rate "
                        + "(rule inf-v1, not a CPI series), whole KRW; initial capital at turn 0. A function of the "
                        + "turn number only / 이 턴의 물가 가정선: 초기 자금을 고정 가정 비율로 키운 값(규칙 inf-v1, 실제 "
                        + "물가 지수 아님), 원 단위 정수. 0턴은 초기 자금. 턴 번호만의 함수")
        BigDecimal inflationValue,
        @ExposedFrom({"turn_price.price", "season.initial_cash", "season.fee_rate_us", "season.fx_spread_rate"})
        @Schema(requiredMode = RequiredMode.REQUIRED, nullable = true,
                description = "S&P 500 display line at this turn (the US index proxy bought at turn 0 with the whole "
                        + "initial capital and held, in won, same fees), whole KRW; initial capital at turn 0. A "
                        + "display line, not a score term. Null on every item when it cannot be computed / 이 턴의 "
                        + "S&P 500 표시선(미국 지수 대용 종목을 0턴에 초기 자금 전부로 사서 보유, 원화, 같은 수수료), 원 단위 정수. "
                        + "0턴은 초기 자금. 표시선일 뿐 점수 항목이 아니다. 계산할 수 없으면 모든 항목에서 null")
        BigDecimal sp500Value) {
}

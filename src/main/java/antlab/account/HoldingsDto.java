package antlab.account;

import antlab.common.exposure.ExposedFrom;
import antlab.season.FormationDto;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.math.BigDecimal;
import java.util.List;

/**
 * 현재 팀 — 현재 턴의 보유 × 그 턴 가격이다(이번 턴의 매매가 바로 반영되는 실시간 값). 금액은 원 단위 정수 문자열,
 * 비율은 소수 8자리 문자열이다. 매매가 없는 턴이면 총액·보유 평가액·포지션별 평가액이 그 턴의 턴 결과와 같다.
 * {@code currentFormation} 은 지금 적용 중인 포메이션이라 이번 턴의 전술 변경이 바로 보인다. 비중 4개의 합은 각각 한 번 반올림해 1과 최대 2e-8 다를 수 있다. 시드·경로·월 블록·연월·수익률 종류는 싣지 않는다.
 */
@Schema(description = "Holdings of the current turn × that turn's prices (a live value that reflects this turn's "
        + "trades immediately). In a turn without trades, the total, holdings valuation and "
        + "valuation per position equal the turn result of that turn. currentFormation is the "
        + "formation applied now. The sum of the four shares can differ from 1 by at most 2e-8. Seed, path, "
        + "month block, year-month and return kind are not included.\n"
        + "\n"
        + "현재 턴의 보유 × 그 턴 가격(이번 턴의 매매가 바로 반영되는 실시간 값). 매매가 없는 턴이면 총액·보유 평가액·포지션별 평가액이 그 턴의 턴 결과와 같다. "
        + "currentFormation 은 지금 적용 중인 포메이션이다. 비중 4개의 합은 1과 최대 2e-8 다를 수 있다. 시드·경로·월 블록·연월·수익률 종류는 "
        + "싣지 않는다")
public record HoldingsDto(
        @ExposedFrom("season.id")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Season identifier / 시즌 식별자")
        Long seasonId,
        @ExposedFrom("season.current_turn_no")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "The season's current turn (the turn the "
                + "prices are based on) / 시즌의 현재 턴(가격 기준 턴)")
        Integer turnNo,
        @ExposedFrom("cash_account.balance")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Cash balance (now), whole KRW / 현금 잔액(지금), "
                + "원 단위 정수")
        BigDecimal cashBalance,
        @ExposedFrom({"holding.quantity", "turn_price.price"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Holdings valuation = Σ quantity × current "
                + "turn price, whole KRW / 보유 평가액 = Σ 수량 × 현재 턴 가격, 원 단위 정수")
        BigDecimal holdingsValue,
        @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Total valuation = cash + holdings "
                + "valuation, whole KRW / 총 평가액 = 현금 + 보유 평가액, 원 단위 정수")
        BigDecimal totalValue,
        @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance", "lineup.declared_position"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Goalkeeper valuation (cash included, total "
                + "− the other three), whole KRW / 골키퍼 평가액(현금 포함, 총액 − 나머지 셋), 원 단위 정수")
        BigDecimal goalkeeperValue,
        @ExposedFrom({"holding.quantity", "turn_price.price", "lineup.declared_position"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Defender valuation, whole KRW / 수비수 평가액, 원 "
                + "단위 정수")
        BigDecimal defenderValue,
        @ExposedFrom({"holding.quantity", "turn_price.price", "lineup.declared_position"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Midfielder valuation, whole KRW / 미드필더 평가액, "
                + "원 단위 정수")
        BigDecimal midfielderValue,
        @ExposedFrom({"holding.quantity", "turn_price.price", "lineup.declared_position"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Attacker valuation, whole KRW / 공격수 평가액, 원 "
                + "단위 정수")
        BigDecimal forwardValue,
        @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance", "lineup.declared_position"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Goalkeeper share = valuation ÷ total "
                + "valuation, 8 decimal places / 골키퍼 비중 = 평가액 ÷ 총 평가액, 소수 8자리")
        BigDecimal goalkeeperWeight,
        @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance", "lineup.declared_position"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Defender share, 8 decimal places / 수비수 비중, "
                + "소수 8자리")
        BigDecimal defenderWeight,
        @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance", "lineup.declared_position"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Midfielder share, 8 decimal places / 미드필더 "
                + "비중, 소수 8자리")
        BigDecimal midfielderWeight,
        @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance", "lineup.declared_position"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Attacker share, 8 decimal places / 공격수 비중, "
                + "소수 8자리")
        BigDecimal forwardWeight,
        @Schema(requiredMode = RequiredMode.REQUIRED)
        FormationDto currentFormation,
        @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance", "lineup.declared_position",
                "season.current_goalkeeper"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Goalkeeper share − current formation "
                + "(positive = more than the target), 8 decimal places / 골키퍼 비중 − 현재 포메이션(양수 = 목표보다 많음), 소수 "
                + "8자리")
        BigDecimal goalkeeperGap,
        @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance", "lineup.declared_position",
                "season.current_defender"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Defender share − current formation, 8 "
                + "decimal places / 수비수 비중 − 현재 포메이션, 소수 8자리")
        BigDecimal defenderGap,
        @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance", "lineup.declared_position",
                "season.current_midfielder"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Midfielder share − current formation, 8 "
                + "decimal places / 미드필더 비중 − 현재 포메이션, 소수 8자리")
        BigDecimal midfielderGap,
        @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance", "lineup.declared_position",
                "season.current_forward"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Attacker share − current formation, 8 "
                + "decimal places / 공격수 비중 − 현재 포메이션, 소수 8자리")
        BigDecimal forwardGap,
        @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance", "lineup.declared_position",
                "season.current_goalkeeper", "season.current_defender",
                "season.current_midfielder", "season.current_forward"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Formation deviation = sum of |share − "
                + "current formation| over the positions, 8 decimal places\n"
                + "\n"
                + "포메이션 이탈 = 포지션별 |비중 − 현재 포메이션|의 합, 소수 8자리")
        BigDecimal formationDeviation,
        @ExposedFrom({"holding.quantity", "holding.avg_price", "turn_price.price"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Total unrealised P&L of all holdings = holdings "
                + "valuation − Σ quantity × average cost (fees and FX cost excluded; future sell fee and tax not "
                + "deducted), rounded once, whole KRW. Cash is not part of it. Display only. The per-holding values can "
                + "differ from this total by a few won / 전체 평가손익 = 보유 평가액 − Σ 수량 × 평균단가(수수료·환전 비용 제외, "
                + "앞으로의 매도 수수료·세금은 빼지 않음), 한 번 반올림, 원 단위 정수. 현금은 포함하지 않는다. 표시용. "
                + "종목별 값의 합과 몇 원 다를 수 있다")
        BigDecimal unrealizedPnl,
        @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance",
                "asset_position.up_participation", "asset_position.down_participation"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Offence-defence balance of the team: its past "
                + "behaviour, not a forecast / 팀의 공수 균형: 과거 움직임이며 예측이 아니다")
        BalanceDto balance,
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Holdings with quantity 1 or more (ascending "
                + "asset number) / 수량 1 이상인 보유(종목 번호 오름차순)")
        List<HoldingDto> holdings) {

    /**
     * The team's weighted participation in rising and falling markets (PLAN §1.3). Neutral: there is no target zone.
     * The inputs go through the season's name view, so a masked asset contributes its two-decimal value.
     */
    @Schema(description = "Weighted up and down participation of the team and the stress line they imply. The "
            + "participation and stress values have two decimal places of precision in every mode (sent as scale-8 "
            + "strings); unjudgedWeight has eight. A past-behaviour reading, not a forecast / 팀의 가중 상승·하락 참여율과 "
            + "그에 따른 스트레스 값. 참여율과 스트레스 값은 모든 모드에서 정밀도가 소수 2자리이고(소수 8자리 문자열로 "
            + "보낸다) unjudgedWeight 는 소수 8자리다. 과거 움직임의 읽기이며 예측이 아니다")
    public record BalanceDto(
            @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance",
                    "asset_position.up_participation"})
            @Schema(requiredMode = RequiredMode.REQUIRED, types = {"string", "null"},
                    description = "Σ value × up participation over the judged holdings ÷ (total valuation − value of "
                            + "the unjudged holdings). Cash stays in the divisor with participation 0, so an all-cash "
                            + "team reads 0. Null when holdings exist but none has a judgement, or when that divisor "
                            + "is 0 / 판정 있는 보유의 Σ 평가액 × 상승 참여율 ÷ (총 평가액 − 판정 없는 보유의 평가액). 현금은 "
                            + "참여율 0으로 나누는 수에 남으므로 전액 현금이면 0. 보유가 있는데 판정 있는 보유가 없거나 나누는 수가 "
                            + "0이면 null")
            BigDecimal upParticipation,
            @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance",
                    "asset_position.down_participation"})
            @Schema(requiredMode = RequiredMode.REQUIRED, types = {"string", "null"},
                    description = "Σ value × down participation over the judged holdings ÷ (total valuation − value "
                            + "of the unjudged holdings). Null in the same cases as upParticipation / 판정 있는 보유의 Σ "
                            + "평가액 × 하락 참여율 ÷ (총 평가액 − 판정 없는 보유의 평가액). upParticipation 과 같은 경우에 null")
            BigDecimal downParticipation,
            @ExposedFrom({})
            @Schema(requiredMode = RequiredMode.REQUIRED, description = "The market move the stress line assumes, "
                    + "−0.20000000 / 스트레스 값이 가정하는 시장 움직임, −0.20000000")
            BigDecimal stressMarketReturn,
            @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance",
                    "asset_position.down_participation"})
            @Schema(requiredMode = RequiredMode.REQUIRED, types = {"string", "null"},
                    description = "stressMarketReturn × the exact weighted down participation, rounded once to two "
                            + "decimals. Null when the two participation values are null / stressMarketReturn × 정확한 "
                            + "가중 하락 참여율, 한 번 소수 2자리 반올림. 참여율 둘이 null이면 null")
            BigDecimal stressReturn,
            @ExposedFrom({"holding.quantity", "turn_price.price", "cash_account.balance",
                    "asset_position.up_participation", "asset_position.down_participation"})
            @Schema(requiredMode = RequiredMode.REQUIRED, description = "Share of the total valuation held in "
                    + "holdings without a judgement. They are left out of the participation sums and of their divisor, "
                    + "8 decimal places / 판정 없는 보유가 총 평가액에서 차지하는 비중. 참여율의 합과 나누는 수에서 뺀다. "
                    + "소수 8자리")
            BigDecimal unjudgedWeight) {
    }
}

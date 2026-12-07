package antlab.account;

import antlab.common.money.MoneyMath;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * The offence-defence balance of a team (PLAN §1.3): the holding-weighted up and down participation and the
 * stress line it implies. A display of the team's past behaviour, not a forecast and not a score term. Cash
 * has weight and participation 0, so it pulls both averages toward 0 (an all-cash team reads 0 and 0). A holding
 * without a judgement is left out of the sums and its weight is reported; when holdings exist and none is judged,
 * the three values are null. Every result is rounded once, to two decimals, from exact sums.
 */
public final class TeamBalance {

    /** The market move the stress line assumes. */
    static final BigDecimal STRESS_MARKET_RETURN = new BigDecimal("-0.2");

    private static final int SCALE = 2;

    private TeamBalance() {
    }

    /** One holding: its value in whole won and its participation as the season shows it (null = no judgement). */
    public record Line(BigDecimal value, BigDecimal upParticipation, BigDecimal downParticipation) {

        boolean judged() {
            return upParticipation != null && downParticipation != null;
        }
    }

    /** {@code total} is cash plus every holding value, so a weight is {@code value / total}. */
    public static HoldingsDto.BalanceDto of(List<Line> lines, BigDecimal total) {
        BigDecimal upSum = BigDecimal.ZERO;
        BigDecimal downSum = BigDecimal.ZERO;
        BigDecimal unjudgedValue = BigDecimal.ZERO;
        boolean anyJudged = false;
        for (Line line : lines) {
            if (line.judged()) {
                anyJudged = true;
                upSum = upSum.add(line.value().multiply(line.upParticipation()));
                downSum = downSum.add(line.value().multiply(line.downParticipation()));
            } else {
                unjudgedValue = unjudgedValue.add(line.value());
            }
        }
        BigDecimal unjudgedWeight = total.signum() == 0 ? BigDecimal.ZERO : MoneyMath.ratio(unjudgedValue, total);
        BigDecimal stressMarket = MoneyMath.exactRate(STRESS_MARKET_RETURN);
        if (total.signum() == 0 || (!anyJudged && !lines.isEmpty())) {
            return new HoldingsDto.BalanceDto(null, null, stressMarket, null, MoneyMath.exactRate(unjudgedWeight));
        }
        BigDecimal up = upSum.divide(total, SCALE, RoundingMode.HALF_UP);
        BigDecimal down = downSum.divide(total, SCALE, RoundingMode.HALF_UP);
        BigDecimal stress = STRESS_MARKET_RETURN.multiply(downSum).divide(total, SCALE, RoundingMode.HALF_UP);
        return new HoldingsDto.BalanceDto(MoneyMath.exactRate(up), MoneyMath.exactRate(down), stressMarket,
                MoneyMath.exactRate(stress), MoneyMath.exactRate(unjudgedWeight));
    }
}

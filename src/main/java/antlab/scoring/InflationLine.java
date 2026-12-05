package antlab.scoring;

import antlab.common.money.MoneyMath;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * The inflation reference line ({@code inf-v1}): initial cash grown by a flat monthly factor, one turn per month.
 * A pure function of the turn number, so it carries no date information. Rounded once, to whole won.
 */
public final class InflationLine {

    private InflationLine() {
    }

    /** Whole-won value at one turn; turn 0 is the initial cash. */
    public static BigDecimal valueAt(BigDecimal initialCash, int turnNo) {
        if (turnNo < 0) {
            throw new IllegalArgumentException("턴 번호는 0 이상이어야 한다");
        }
        BigDecimal raw = initialCash.multiply(ReportRules.INFLATION_MONTHLY_FACTOR.pow(turnNo));
        return MoneyMath.exactWon(MoneyMath.roundWon(raw));
    }

    /** Whole-won values for turns 0..lastTurnNo. */
    public static List<BigDecimal> values(BigDecimal initialCash, int lastTurnNo) {
        List<BigDecimal> out = new ArrayList<>(lastTurnNo + 1);
        for (int turnNo = 0; turnNo <= lastTurnNo; turnNo++) {
            out.add(valueAt(initialCash, turnNo));
        }
        return out;
    }
}

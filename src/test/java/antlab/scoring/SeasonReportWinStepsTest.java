package antlab.scoring;

import static antlab.scoring.SeasonReportFixtures.bd;
import static antlab.scoring.SeasonReportFixtures.threeTurns;
import static antlab.scoring.SeasonReportFixtures.turn;
import static org.assertj.core.api.Assertions.assertThat;

import antlab.scoring.SeasonReportSources.SeasonFacts;
import antlab.scoring.SeasonReportSources.TurnFact;
import antlab.season.SeasonStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The three win steps, the deep-loss turn and the recovery return, on the three-turn season of {@link SeasonReportFixtures}:
 * initial 30,000,000; the inflation line ends at 30,185,768 (Python Decimal, rounded once); the market baseline ends at 32,884,069.
 */
class SeasonReportWinStepsTest {

    private static final long INFLATION_END = 30_185_768L;
    private static final long BASELINE_END = 32_884_069L;

    private static SeasonFacts season(SeasonReportSources s, String riskLimit, boolean abandoned) {
        SeasonFacts f = s.season();
        return new SeasonFacts(SeasonStatus.FINISHED, f.pathLength(), f.currentTurnNo(), f.initialCash(), bd(riskLimit),
                f.feeRateKr(), f.feeRateUs(), f.fxSpreadRate(), f.startGoalkeeper(), f.startDefender(),
                f.startMidfielder(), f.startForward(), abandoned);
    }

    /** The fixture with its last total changed and the drawdowns replaced; the risk limit is wide so nothing breaches. */
    private static SeasonReportDto report(long lastTotal, String d1, String d2, String d3, boolean abandoned) {
        SeasonReportSources base = threeTurns();
        List<TurnFact> turns = List.of(turn(1, 30_300_000, d1, 6_060_000, 9_090_000, 9_090_000, 6_060_000),
                turn(2, 29_700_000, d2, 5_000_000, 9_000_000, 9_700_000, 6_000_000),
                turn(3, lastTotal, d3, 7_000_000, 8_000_000, 7_900_002, 8_000_000));
        SeasonReportSources s = SeasonReportFixtures.withTurns(base, turns);
        s = SeasonReportFixtures.withSeason(s, season(s, "-0.99000000", abandoned));
        return SeasonReportCalculator.calculate(s);
    }

    private static SeasonReportDto report(long lastTotal) {
        return report(lastTotal, "0.00000000", "-0.01980198", "0.00000000", false);
    }

    @Test
    void the_inflation_line_ends_where_the_rule_says_and_the_s_and_p_line_is_hand_worked() {
        SeasonReportDto dto = SeasonReportCalculator.calculate(threeTurns());
        assertThat(dto.inflationAnnualRate().toPlainString()).isEqualTo("0.02500000");
        assertThat(dto.inflationFinalValue().toPlainString()).isEqualTo(Long.toString(INFLATION_END));
        // 426 shares at 70,000 -> 77,000 plus leftover cash 1,080 (see Sp500LineTest)
        assertThat(dto.sp500FinalValue().toPlainString()).isEqualTo("32803080");
    }

    @Test
    void ending_exactly_on_the_inflation_line_is_not_beating_it() {
        assertThat(report(INFLATION_END).winSteps().beatInflation()).isFalse();
        assertThat(report(INFLATION_END + 1).winSteps().beatInflation()).isTrue();
        assertThat(report(INFLATION_END - 1).winSteps().beatInflation()).isFalse();
    }

    @Test
    void ending_exactly_on_the_market_baseline_matches_the_market() {
        assertThat(report(BASELINE_END).winSteps().matchedMarket()).isTrue();
        assertThat(report(BASELINE_END + 1).winSteps().matchedMarket()).isTrue();
        assertThat(report(BASELINE_END - 1).winSteps().matchedMarket()).isFalse();
    }

    @Test
    void survival_needs_no_breach_and_no_abandon() {
        assertThat(report(30_900_002L).winSteps().survived()).isTrue();
        assertThat(report(30_900_002L, "0.00000000", "-0.01980198", "0.00000000", true).winSteps().survived()).isFalse();
        // the fixture's own risk limit (-0.01) is breached at turn 2
        assertThat(SeasonReportCalculator.calculate(threeTurns()).winSteps().survived()).isFalse();
    }

    @Test
    void the_deep_loss_turn_is_the_first_turn_at_or_below_minus_half() {
        assertThat(report(30_900_002L).deepLossTurnNo()).isNull();
        assertThat(report(30_900_002L, "-0.49999999", "-0.50000000", "-0.60000000", false).deepLossTurnNo()).isEqualTo(2);
        assertThat(report(30_900_002L, "-0.49999999", "-0.40000000", "-0.10000000", false).deepLossTurnNo()).isNull();
    }

    @Test
    void the_recovery_needed_follows_l_over_one_minus_l() {
        assertThat(report(30_900_002L, "-0.10000000", "-0.50000000", "0.00000000", false).recoveryNeeded().toPlainString())
                .isEqualTo("1.00000000");
        assertThat(report(30_900_002L, "-0.10000000", "-0.20000000", "0.00000000", false).recoveryNeeded().toPlainString())
                .isEqualTo("0.25000000");
        assertThat(report(30_900_002L, "0.00000000", "0.00000000", "0.00000000", false).recoveryNeeded().toPlainString())
                .isEqualTo("0.00000000");
        // -0.3421 -> 0.3421 / 0.6579 = 0.51998784 divided once to 8 places
        assertThat(report(30_900_002L, "-0.34210000", "0.00000000", "0.00000000", false).recoveryNeeded().toPlainString())
                .isEqualTo("0.51998784");
        assertThat(report(30_900_002L, "-1.00000000", "0.00000000", "0.00000000", false).recoveryNeeded()).isNull();
    }

    @Test
    void a_drawdown_exactly_at_the_limit_survives_and_one_unit_beyond_does_not() {
        SeasonReportSources base = threeTurns();
        List<TurnFact> turns = List.of(turn(1, 30_300_000, "0.00000000", 6_060_000, 9_090_000, 9_090_000, 6_060_000),
                turn(2, 29_700_000, "-0.10000000", 5_000_000, 9_000_000, 9_700_000, 6_000_000),
                turn(3, 30_900_002, "0.00000000", 7_000_000, 8_000_000, 7_900_002, 8_000_000));
        SeasonReportSources withTurns = SeasonReportFixtures.withTurns(base, turns);

        SeasonReportDto atLimit = SeasonReportCalculator.calculate(
                SeasonReportFixtures.withSeason(withTurns, season(withTurns, "-0.10000000", false)));
        SeasonReportDto beyond = SeasonReportCalculator.calculate(
                SeasonReportFixtures.withSeason(withTurns, season(withTurns, "-0.09999999", false)));

        assertThat(atLimit.riskBreachTurns()).isZero();
        assertThat(atLimit.winSteps().survived()).isTrue();
        assertThat(beyond.riskBreachTurns()).isEqualTo(1);
        assertThat(beyond.winSteps().survived()).isFalse();
    }
}

package antlab.account;

import static org.assertj.core.api.Assertions.assertThat;

import antlab.account.TeamBalance.Line;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The balance indicator's arithmetic: weighted sums over exact values, one rounding at the end, no browser-side maths. */
class TeamBalanceTest {

    private static BigDecimal d(String value) {
        return new BigDecimal(value);
    }

    private static Line line(String value, String up, String down) {
        return new Line(d(value), up == null ? null : d(up), down == null ? null : d(down));
    }

    @Test
    void an_all_cash_team_reads_zero_and_zero() {
        HoldingsDto.BalanceDto b = TeamBalance.of(List.of(), d("100000000"));
        assertThat(b.upParticipation()).isEqualTo(d("0.00000000"));
        assertThat(b.downParticipation()).isEqualTo(d("0.00000000"));
        assertThat(b.stressReturn()).isEqualTo(d("0.00000000"));
        assertThat(b.stressMarketReturn()).isEqualTo(d("-0.20000000"));
        assertThat(b.unjudgedWeight()).isEqualTo(d("0.00000000"));
    }

    @Test
    void one_holding_at_sixty_percent_is_weighted_and_the_stress_rounds_once_from_the_exact_sum() {
        HoldingsDto.BalanceDto b = TeamBalance.of(List.of(line("600", "1.50", "1.20")), d("1000"));
        assertThat(b.upParticipation()).isEqualTo(d("0.90000000"));
        assertThat(b.downParticipation()).isEqualTo(d("0.72000000"));
        // exact −0.2 × 0.72 = −0.144, then the one two-decimal rounding
        assertThat(b.stressReturn()).isEqualTo(d("-0.14000000"));
        assertThat(b.unjudgedWeight()).isEqualTo(d("0.00000000"));
    }

    @Test
    void a_holding_without_a_judgement_leaves_both_the_sum_and_the_divisor_and_its_weight_is_reported() {
        // cash 400, judged 400, unjudged 200: the divisor is 1000 − 200 = 800, cash stays in it with participation 0
        HoldingsDto.BalanceDto b = TeamBalance.of(
                List.of(line("400", "1.00", "0.50"), line("200", null, null)), d("1000"));
        assertThat(b.upParticipation()).isEqualTo(d("0.50000000"));
        assertThat(b.downParticipation()).isEqualTo(d("0.25000000"));
        assertThat(b.stressReturn()).isEqualTo(d("-0.05000000"));
        assertThat(b.unjudgedWeight()).isEqualTo(d("0.20000000"));
    }

    @Test
    void a_half_judged_holding_counts_as_unjudged() {
        HoldingsDto.BalanceDto b = TeamBalance.of(List.of(line("500", "1.00", null)), d("1000"));
        assertThat(b.upParticipation()).isNull();
        assertThat(b.downParticipation()).isNull();
        assertThat(b.unjudgedWeight()).isEqualTo(d("0.50000000"));
    }

    @Test
    void holdings_with_no_judgement_give_nulls_but_still_report_the_weight() {
        HoldingsDto.BalanceDto b = TeamBalance.of(List.of(line("250", null, null)), d("1000"));
        assertThat(b.upParticipation()).isNull();
        assertThat(b.downParticipation()).isNull();
        assertThat(b.stressReturn()).isNull();
        assertThat(b.stressMarketReturn()).isEqualTo(d("-0.20000000"));
        assertThat(b.unjudgedWeight()).isEqualTo(d("0.25000000"));
    }

    @Test
    void holdings_that_are_all_unjudged_with_no_cash_leave_a_zero_divisor_and_give_nulls() {
        HoldingsDto.BalanceDto b = TeamBalance.of(List.of(line("1000", null, null)), d("1000"));
        assertThat(b.upParticipation()).isNull();
        assertThat(b.downParticipation()).isNull();
        assertThat(b.stressReturn()).isNull();
        assertThat(b.unjudgedWeight()).isEqualTo(d("1.00000000"));
    }

    @Test
    void a_zero_total_gives_nulls() {
        HoldingsDto.BalanceDto b = TeamBalance.of(List.of(), d("0"));
        assertThat(b.upParticipation()).isNull();
        assertThat(b.unjudgedWeight()).isEqualTo(d("0.00000000"));
    }

    @Test
    void the_weight_is_not_rounded_to_eight_decimals_before_it_is_multiplied() {
        // exact 1 × 1000000 ÷ 200000001 = 0.0049999999… → 0.00; a weight rounded first (0.00000001) would give 0.01
        HoldingsDto.BalanceDto b = TeamBalance.of(List.of(line("1", "1000000", "1000000")), d("200000001"));
        assertThat(b.upParticipation()).isEqualTo(d("0.00000000"));
        assertThat(b.downParticipation()).isEqualTo(d("0.00000000"));
    }

    @Test
    void the_sum_is_rounded_once_not_term_by_term() {
        // each term is 0.005 (round half up would make 0.01 apiece = 0.02); the exact sum 0.01 is rounded once
        HoldingsDto.BalanceDto b = TeamBalance.of(
                List.of(line("5", "1.00", "1.00"), line("5", "1.00", "1.00")), d("1000"));
        assertThat(b.upParticipation()).isEqualTo(d("0.01000000"));
        assertThat(b.downParticipation()).isEqualTo(d("0.01000000"));
        // a lone tie rounds half up
        HoldingsDto.BalanceDto tie = TeamBalance.of(List.of(line("5", "1.00", "1.00")), d("1000"));
        assertThat(tie.upParticipation()).isEqualTo(d("0.01000000"));
    }

    @Test
    void two_decimal_inputs_stay_two_decimal_results_in_scale_eight() {
        HoldingsDto.BalanceDto b = TeamBalance.of(List.of(line("333", "1.11", "0.77")), d("1000"));
        assertThat(b.upParticipation().scale()).isEqualTo(8);
        assertThat(b.upParticipation()).isEqualTo(d("0.37000000"));
        assertThat(b.downParticipation()).isEqualTo(d("0.26000000"));
    }
}

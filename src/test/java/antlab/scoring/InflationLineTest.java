package antlab.scoring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The inflation line {@code inf-v1}; expected values were worked with Python Decimal, not with this code. */
class InflationLineTest {

    private static final BigDecimal HUNDRED_MILLION = new BigDecimal("100000000.0000");

    @Test
    void turn_zero_is_the_initial_cash_in_whole_won() {
        assertThat(InflationLine.valueAt(HUNDRED_MILLION, 0).toPlainString()).isEqualTo("100000000");
    }

    @Test
    void one_turn_is_the_monthly_factor_exactly() {
        assertThat(InflationLine.valueAt(HUNDRED_MILLION, 1).toPlainString()).isEqualTo("100205984");
    }

    @Test
    void twelve_turns_give_a_little_over_two_and_a_half_percent_rounded_once() {
        // 100,000,000 x 1.00205984^12 = 102,500,004.578... -> 102,500,005
        assertThat(InflationLine.valueAt(HUNDRED_MILLION, 12).toPlainString()).isEqualTo("102500005");
    }

    @Test
    void the_line_rounds_the_real_value_once_not_turn_by_turn() {
        // 30,000,000 x 1.00205984^3 = 30,185,767.727 -> 30,185,768
        assertThat(InflationLine.valueAt(new BigDecimal("30000000.0000"), 3).toPlainString()).isEqualTo("30185768");
    }

    @Test
    void values_cover_turn_zero_to_the_last_turn() {
        List<BigDecimal> values = InflationLine.values(HUNDRED_MILLION, 2);
        assertThat(values).hasSize(3);
        assertThat(values.get(0).toPlainString()).isEqualTo("100000000");
        assertThat(values.get(2).scale()).isZero();
    }

    @Test
    void a_negative_turn_is_refused() {
        assertThatThrownBy(() -> InflationLine.valueAt(HUNDRED_MILLION, -1)).isInstanceOf(IllegalArgumentException.class);
    }
}

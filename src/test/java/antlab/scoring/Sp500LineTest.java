package antlab.scoring;

import static antlab.scoring.SeasonReportFixtures.KR;
import static antlab.scoring.SeasonReportFixtures.US;
import static antlab.scoring.SeasonReportFixtures.prices;
import static antlab.scoring.SeasonReportFixtures.won;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import antlab.scoring.SeasonReportSources.AssetKey;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Hand-worked: initial 30,000,000, US rate 0.2 % + FX 0.4 % = 0.6 %, SPY at 70,000 at turn 0.
 * Shares = floor(30,000,000 / (70,000 x 1.006)) = 426; cost 426 x 70,000 = 29,820,000, fee 178,920, leftover cash 1,080.
 * Value at turn t = 426 x price + 1,080.
 */
class Sp500LineTest {

    private static final Map<AssetKey, List<BigDecimal>> PRICES = Map.of(
            KR, prices(30_000, 31_000, 29_000, 33_001), US, prices(70_000, 72_000, 68_000, 77_000));

    private static BigDecimal value(int turnNo) {
        return Sp500Line.valueAt(won(30_000_000), new BigDecimal("0.00100000"), new BigDecimal("0.00200000"),
                new BigDecimal("0.00400000"), PRICES, turnNo);
    }

    @Test
    void value_is_whole_shares_of_spy_plus_the_leftover_cash() {
        // turn 0 is listed as the initial cash by the line readers; valueAt(0) would show the fee already paid
        assertThat(value(0)).isEqualByComparingTo(won(29_821_080));
        assertThat(value(1)).isEqualByComparingTo(won(30_673_080));
        assertThat(value(2).compareTo(won(28_969_080))).isZero();
        assertThat(value(3).compareTo(won(32_803_080))).isZero();
    }

    @Test
    void the_kr_series_does_not_matter() {
        BigDecimal other = Sp500Line.valueAt(won(30_000_000), new BigDecimal("0.00100000"),
                new BigDecimal("0.00200000"), new BigDecimal("0.00400000"),
                Map.of(US, PRICES.get(US)), 3);
        assertThat(other.compareTo(value(3))).isZero();
    }

    @Test
    void a_missing_or_short_spy_series_is_refused() {
        assertThatThrownBy(() -> Sp500Line.requirePrices(Map.of(KR, PRICES.get(KR)), 3))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> Sp500Line.requirePrices(Map.of(US, prices(70_000, 72_000)), 3))
                .isInstanceOf(IllegalStateException.class);
        Sp500Line.requirePrices(Map.of(US, PRICES.get(US)), 3);
    }
}

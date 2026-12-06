package antlab.scoring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import antlab.asset.Position;
import antlab.scoring.SeasonReportSources.AssetKey;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The season-measured position rule shared by the report and the review. */
class SeasonMeasuredPositionsTest {

    private static final AssetKey KR = new AssetKey("KR", "069500");
    private static final AssetKey US = new AssetKey("US", "SPY");
    private static final AssetKey AMPLIFIER = new AssetKey("KR", "AMP");
    private static final AssetKey DAMPER = new AssetKey("KR", "DMP");

    /** Alternating up and down months, scaled; the market itself is the scale 1. */
    private static List<BigDecimal> series(int months, String scale) {
        List<BigDecimal> out = new ArrayList<>();
        BigDecimal k = new BigDecimal(scale);
        for (int i = 0; i < months; i++) {
            out.add((i % 2 == 0 ? new BigDecimal("0.05") : new BigDecimal("-0.04")).multiply(k));
        }
        return out;
    }

    private static Map<AssetKey, List<BigDecimal>> pool(int months) {
        Map<AssetKey, List<BigDecimal>> pool = new LinkedHashMap<>();
        pool.put(KR, series(months, "1"));
        pool.put(US, series(months, "1"));
        pool.put(AMPLIFIER, series(months, "1.5"));
        pool.put(DAMPER, series(months, "0.5"));
        return pool;
    }

    @Test
    void sixMonthsAreEnoughAndTheRuleEqualsTheMeterDirectly() {
        Map<AssetKey, List<BigDecimal>> pool = pool(12);

        Map<AssetKey, Position> measured = SeasonMeasuredPositions.measure(pool, 12);

        List<BigDecimal> market = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            market.add(PositionMeter.marketReturn(pool.get(KR).get(i), pool.get(US).get(i)));
        }
        Map<AssetKey, PositionMeter.Metrics> metrics = new LinkedHashMap<>();
        pool.forEach((key, returns) -> metrics.put(key, PositionMeter.measure(returns, market, ReportRules.SEASON_MIN_MONTHS,
                ReportRules.SEASON_MIN_UP, ReportRules.SEASON_MIN_DOWN)));
        assertThat(measured).isEqualTo(PositionMeter.classifyPool(metrics, PositionMeter.maxDrawdown(market)));
        assertThat(measured).containsKeys(KR, US, AMPLIFIER, DAMPER);
    }

    @Test
    void fewerThanSixMonthsMeasureNothing() {
        assertThat(SeasonMeasuredPositions.measure(pool(5), 5)).isEmpty();
    }

    @Test
    void aPoolWithoutTheMarketProxyIsAContradictorySource() {
        Map<AssetKey, List<BigDecimal>> pool = pool(12);
        pool.remove(US);

        assertThatThrownBy(() -> SeasonMeasuredPositions.measure(pool, 12)).isInstanceOf(IllegalStateException.class);
    }

    private static List<BigDecimal> list(String... values) {
        List<BigDecimal> out = new ArrayList<>();
        for (String v : values) {
            out.add(v == null ? null : new BigDecimal(v));
        }
        return out;
    }

    private static Map<AssetKey, List<BigDecimal>> poolOf(List<BigDecimal> market, List<BigDecimal> asset) {
        Map<AssetKey, List<BigDecimal>> pool = new LinkedHashMap<>();
        pool.put(KR, market);
        pool.put(US, market);
        pool.put(AMPLIFIER, asset);
        return pool;
    }

    @Test
    void exactlySixMonthsWithThreeUpAndThreeDownIsMeasured() {
        List<BigDecimal> m = list("0.05", "0.05", "0.05", "-0.05", "-0.05", "-0.05");

        Map<AssetKey, Position> measured = SeasonMeasuredPositions.measure(poolOf(m, m), 6);

        assertThat(measured).containsKeys(AMPLIFIER, KR, US);
    }

    @Test
    void twoUpMonthsOrTwoDownMonthsAreNotMeasured() {
        List<BigDecimal> twoUp = list("0.05", "0.05", "-0.05", "-0.05", "-0.05", "-0.05");
        List<BigDecimal> twoDown = list("0.05", "0.05", "0.05", "0.05", "-0.05", "-0.05");

        assertThat(SeasonMeasuredPositions.measure(poolOf(twoUp, twoUp), 6)).isEmpty();
        assertThat(SeasonMeasuredPositions.measure(poolOf(twoDown, twoDown), 6)).isEmpty();
    }

    @Test
    void aLongPathWithOnlyFiveReturnsOfTheAssetIsNotMeasuredForThatAsset() {
        List<BigDecimal> m = list("0.05", "0.05", "0.05", "-0.05", "-0.05", "-0.05", "0.05", "-0.05", "0.05", "-0.05", "0.05",
                "-0.05");
        List<BigDecimal> five = list("0.05", "0.05", "0.05", "-0.05", "-0.05", null, null, null, null, null, null, null);

        Map<AssetKey, Position> measured = SeasonMeasuredPositions.measure(poolOf(m, five), 12);

        assertThat(measured).as("the market proxies have 12 months").containsKeys(KR, US);
        assertThat(measured).doesNotContainKey(AMPLIFIER);
    }
}

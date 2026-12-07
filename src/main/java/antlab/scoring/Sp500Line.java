package antlab.scoring;

import antlab.scoring.Phase0MarketBaseline.Leg;
import antlab.scoring.SeasonReportSources.AssetKey;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * The S&P 500 display line: the pool's US proxy (SPY) bought at the turn-0 price with the whole initial cash and held,
 * in won, with the same share-count, fee and FX-spread rule as the market baseline. It is a display line, not a score term.
 */
final class Sp500Line {

    private static final List<Leg> LEGS = List.of(new Leg(Phase0MarketBaseline.BENCH_US, BigDecimal.ONE));

    private Sp500Line() {
    }

    /** Requires the SPY series for turns 0..turnNo. */
    static void requirePrices(Map<AssetKey, List<BigDecimal>> prices, int turnNo) {
        Phase0MarketBaseline.requirePrices(prices, turnNo, LEGS);
    }

    /** Raw (unrounded-to-won) value at one turn; the prices must already satisfy {@link #requirePrices}. */
    static BigDecimal valueAt(BigDecimal initialCash, BigDecimal feeRateKr, BigDecimal feeRateUs,
            BigDecimal fxSpreadRate, Map<AssetKey, List<BigDecimal>> prices, int turnNo) {
        return Phase0MarketBaseline.valueAt(initialCash, feeRateKr, feeRateUs, fxSpreadRate, prices, turnNo, LEGS);
    }
}

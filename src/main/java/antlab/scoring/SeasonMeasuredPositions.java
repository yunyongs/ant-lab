package antlab.scoring;

import antlab.asset.Position;
import antlab.scoring.SeasonReportSources.AssetKey;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The season-measured position of every pool asset (PLAN §4.10, third position): the pool judged again on the monthly KRW returns of
 * turns 1..T. One rule for the report and the review, so the two readers cannot drift. A missing value means the season has too few
 * up or down market months to measure (PLAN §4.10: 6 months, 3 up, 3 down). A pool without the market proxy is a contradictory source.
 */
public final class SeasonMeasuredPositions {

    private static final AssetKey BENCH_KR = new AssetKey(ReportRules.BENCH_KR_MARKET, ReportRules.BENCH_KR_TICKER);
    private static final AssetKey BENCH_US = new AssetKey(ReportRules.BENCH_US_MARKET, ReportRules.BENCH_US_TICKER);

    private SeasonMeasuredPositions() {
    }

    /** {@code poolReturns}: each pool asset's KRW monthly returns for turns 1..{@code turns}, the two market proxies included. */
    public static Map<AssetKey, Position> measure(Map<AssetKey, List<BigDecimal>> poolReturns, int turns) {
        // the market is the proxy pair, and the relative ranking needs the whole pool
        List<BigDecimal> market = new ArrayList<>();
        List<BigDecimal> krReturns = poolReturns.get(BENCH_KR);
        List<BigDecimal> usReturns = poolReturns.get(BENCH_US);
        if (krReturns == null || usReturns == null) {
            throw new IllegalStateException("시즌 실측 원천이 모순이다: 시장 대용 종목이 풀에 없다");
        }
        for (int i = 0; i < turns; i++) {
            market.add(PositionMeter.marketReturn(krReturns.get(i), usReturns.get(i)));
        }
        Map<AssetKey, PositionMeter.Metrics> metrics = new LinkedHashMap<>();
        for (Map.Entry<AssetKey, List<BigDecimal>> pool : poolReturns.entrySet()) {
            metrics.put(pool.getKey(), PositionMeter.measure(pool.getValue(), market, ReportRules.SEASON_MIN_MONTHS,
                    ReportRules.SEASON_MIN_UP, ReportRules.SEASON_MIN_DOWN));
        }
        return PositionMeter.classifyPool(metrics, PositionMeter.maxDrawdown(market));
    }
}

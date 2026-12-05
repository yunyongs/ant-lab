package antlab.scoring;

import antlab.common.money.MoneyMath;
import antlab.scoring.SeasonReportSources.AssetKey;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Computes the in-season market benchmark line from the same stored prices as the season report. */
@Component
public final class MarketBenchmarkLine {

    private static final Logger LOG = LoggerFactory.getLogger(MarketBenchmarkLine.class);

    private final SeasonReportQuery reportQuery;

    public MarketBenchmarkLine(SeasonReportQuery reportQuery) {
        this.reportQuery = reportQuery;
    }

    /** The two stored-price lines; each is null when it cannot be computed, independently of the other. */
    public record Lines(List<BigDecimal> market, List<BigDecimal> sp500) {
    }

    /** Returns whole-won values for turns 0..current, or empty when the benchmark cannot be computed. */
    public Optional<List<BigDecimal>> wonValues(long seasonId, int currentTurnNo, BigDecimal initialCash,
            BigDecimal feeRateKr, BigDecimal feeRateUs, BigDecimal fxSpreadRate) {
        return Optional.ofNullable(lines(seasonId, currentTurnNo, initialCash, feeRateKr, feeRateUs, fxSpreadRate).market());
    }

    /** Market baseline and S&P 500 line from one bounded price read (none at turn 0). */
    public Lines lines(long seasonId, int currentTurnNo, BigDecimal initialCash,
            BigDecimal feeRateKr, BigDecimal feeRateUs, BigDecimal fxSpreadRate) {
        if (currentTurnNo == 0) {
            try {
                List<BigDecimal> start = List.of(MoneyMath.exactWon(initialCash));
                return new Lines(start, start);
            } catch (IllegalArgumentException failure) {
                logUnavailable(seasonId, "whole-won check");
                return new Lines(null, null);
            }
        }

        Map<AssetKey, List<BigDecimal>> prices = reportQuery.benchmarkPrices(seasonId, currentTurnNo);
        List<BigDecimal> market = null;
        try {
            Phase0MarketBaseline.requirePrices(prices, currentTurnNo);
            market = values(initialCash, currentTurnNo, turnNo -> Phase0MarketBaseline.valueAt(initialCash, feeRateKr,
                    feeRateUs, fxSpreadRate, prices, turnNo));
        } catch (IllegalStateException | IllegalArgumentException failure) {
            logUnavailable(seasonId, "market line");
        }
        List<BigDecimal> sp500 = null;
        try {
            Sp500Line.requirePrices(prices, currentTurnNo);
            sp500 = values(initialCash, currentTurnNo, turnNo -> Sp500Line.valueAt(initialCash, feeRateKr, feeRateUs,
                    fxSpreadRate, prices, turnNo));
        } catch (IllegalStateException | IllegalArgumentException failure) {
            logUnavailable(seasonId, "S&P 500 line");
        }
        return new Lines(market, sp500);
    }

    private static List<BigDecimal> values(BigDecimal initialCash, int currentTurnNo, IntFunction<BigDecimal> valueAt) {
        List<BigDecimal> rawValues = new ArrayList<>(currentTurnNo + 1);
        rawValues.add(initialCash);
        for (int turnNo = 1; turnNo <= currentTurnNo; turnNo++) {
            rawValues.add(valueAt.apply(turnNo));
        }
        return rawValues.stream().map(MoneyMath::exactWon).toList();
    }

    private static void logUnavailable(long seasonId, String check) {
        LOG.error("시장 기준선을 계산할 수 없다: seasonId={} check={}", seasonId, check);
    }
}

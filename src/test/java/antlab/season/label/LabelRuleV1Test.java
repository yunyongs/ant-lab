package antlab.season.label;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import antlab.asset.AssetType;
import antlab.asset.Market;
import antlab.asset.Position;
import antlab.season.label.LabelRuleV1.Input;
import antlab.season.label.LabelRuleV1.Result;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class LabelRuleV1Test {

    private static Input stock(long id, Market market, String ticker, String group, Position position) {
        return new Input(id, market, ticker, AssetType.STOCK, group, position);
    }

    private static Input etf(long id, Market market, String ticker) {
        return new Input(id, market, ticker, AssetType.ETF, "주식 지수", Position.MIDFIELDER);
    }

    private static List<Input> pool() {
        List<Input> pool = new ArrayList<>();
        pool.add(stock(1, Market.KR, "000660", "반도체", Position.FORWARD_BREAKOUT));
        pool.add(stock(2, Market.KR, "005930", "반도체", Position.FORWARD_TARGET));
        pool.add(stock(3, Market.KR, "000990", "반도체", Position.FORWARD_DEFENSIVE));
        pool.add(stock(4, Market.US, "NVDA", "반도체", Position.FORWARD_BREAKOUT));
        pool.add(stock(5, Market.US, "AMD", "반도체", Position.FORWARD_BREAKOUT));
        pool.add(stock(6, Market.US, "JPM", "금융", Position.DEFENDER));
        pool.add(stock(7, Market.US, "BAC", "금융", Position.DEFENDER));
        pool.add(stock(8, Market.KR, "105560", "금융", Position.GOALKEEPER));
        pool.add(stock(9, Market.KR, "055550", "금융", Position.MIDFIELDER));
        pool.add(etf(10, Market.KR, "069500"));
        pool.add(etf(11, Market.US, "SPY"));
        return pool;
    }

    private static Map<Long, Result> byAsset(List<Result> results) {
        return results.stream().collect(Collectors.toMap(Result::assetId, r -> r));
    }

    @Test
    void sameSeedSameLabels() {
        List<Input> reversed = new ArrayList<>(pool());
        Collections.reverse(reversed);

        assertThat(LabelRuleV1.assign(42L, pool())).isEqualTo(LabelRuleV1.assign(42L, pool()))
                .isEqualTo(LabelRuleV1.assign(42L, reversed));
    }

    @Test
    void differentSeedDifferentLetters() {
        Set<Map<Long, String>> seen = new HashSet<>();
        Set<Map<Long, Integer>> ids = new HashSet<>();
        for (long seed = 1; seed <= 20; seed++) {
            Map<Long, Result> r = byAsset(LabelRuleV1.assign(seed, pool()));
            seen.add(r.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> String.valueOf(e.getValue().label()))));
            ids.add(r.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().publicId())));
        }
        assertThat(seen).as("the three KR semiconductor forwards are shuffled across seeds").hasSizeGreaterThan(1);
        assertThat(ids).as("public ids differ per season").hasSize(20);
    }

    @Test
    void stocksMaskedEtfsNot() {
        Map<Long, Result> r = byAsset(LabelRuleV1.assign(7L, pool()));

        assertThat(r.values().stream().filter(Result::masked).count()).isEqualTo(9);
        assertThat(r.get(10L).label()).isNull();
        assertThat(r.get(11L).label()).isNull();
        assertThat(r.get(10L).masked()).isFalse();
    }

    @Test
    void labelFormat() {
        for (Result r : LabelRuleV1.assign(7L, pool())) {
            if (r.masked()) {
                assertThat(r.label()).matches("^(국내|미국) .+ (골키퍼|수비수|미드필더|공격수) [A-Z]$");
            }
        }
        Map<Long, Result> r = byAsset(LabelRuleV1.assign(7L, pool()));
        assertThat(r.get(4L).label()).startsWith("미국 반도체 공격수 ");
        assertThat(r.get(8L).label()).isEqualTo("국내 금융 골키퍼 A");
        // the three KR semiconductor forwards share one bucket although their positions differ in kind
        assertThat(List.of(r.get(1L).label(), r.get(2L).label(), r.get(3L).label()))
                .containsExactlyInAnyOrder("국내 반도체 공격수 A", "국내 반도체 공격수 B", "국내 반도체 공격수 C");
    }

    @Test
    void bucketOver26Fails() {
        assertThat(LabelRuleV1.assign(1L, stocks(26))).hasSize(26);

        assertThatThrownBy(() -> LabelRuleV1.assign(1L, stocks(27))).isInstanceOf(IllegalStateException.class);
    }

    private static List<Input> stocks(int n) {
        return IntStream.rangeClosed(1, n).mapToObj(i -> stock(i, Market.US, String.format("T%03d", i), "반도체", Position.FORWARD_TARGET))
                .toList();
    }

    @Test
    void publicIdsDistinctAndInRange() {
        List<Input> big = new ArrayList<>(stocks(26));
        for (int i = 100; i < 400; i++) {
            big.add(etf(i, Market.KR, String.format("E%04d", i)));
        }
        List<Result> results = LabelRuleV1.assign(99L, big);

        assertThat(results.stream().map(Result::publicId).distinct().count()).isEqualTo(results.size());
        assertThat(results).allSatisfy(r -> assertThat(r.publicId()).isBetween(1_000_000, 9_999_999));
    }
}

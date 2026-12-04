package antlab.season.label;

import static org.assertj.core.api.Assertions.assertThat;

import antlab.asset.AssetType;
import antlab.asset.Market;
import antlab.asset.Position;
import antlab.feed.FeedTemplateCatalog;
import antlab.season.label.LabelRuleV1.Input;
import antlab.season.label.LabelRuleV1.Result;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The rule over the real pool list (db/full/asset.csv): the largest (market, group) of stocks must fit in 26 letters,
 * whatever the positions turn out to be, and every label must be unique. Positions are set to one value, the worst case
 * of one bucket per market and group.
 */
class LabelRuleFullPoolTest {

    private static List<String[]> rows(String file) throws IOException {
        List<String[]> out = new ArrayList<>();
        List<String> lines = Files.readAllLines(Path.of("db/full", file));
        for (String line : lines.subList(1, lines.size())) {
            if (!line.isBlank()) {
                out.add(line.split(",", -1));
            }
        }
        return out;
    }

    /** The full pool as rule inputs, with the real names, tickers and group names kept for the leak checks. */
    private record Loaded(List<Input> pool, Set<String> realTexts, Map<String, Integer> sizes) {
    }

    private static Loaded load() throws IOException {
        Map<String, String> groupNames = new HashMap<>();
        Set<String> realTexts = new HashSet<>();
        for (String[] g : rows("asset_group.csv")) {
            groupNames.put(g[0], g[1]);
            realTexts.add(g[1]);
        }
        List<Input> pool = new ArrayList<>();
        Map<String, Integer> sizes = new HashMap<>();
        long id = 1;
        for (String[] a : rows("asset.csv")) {
            AssetType type = AssetType.valueOf(a[3]);
            String group = groupNames.get(a[5]);
            pool.add(new Input(id++, Market.valueOf(a[0]), a[1], type, group, Position.FORWARD_TARGET));
            realTexts.add(a[1]);
            realTexts.add(a[2]);
            if (type == AssetType.STOCK) {
                sizes.merge(a[0] + "/" + group, 1, Integer::sum);
            }
        }
        return new Loaded(pool, realTexts, sizes);
    }

    @Test
    void largestBucketFitsAndAllLabelsAreUnique() throws IOException {
        Loaded loaded = load();

        assertThat(loaded.sizes().values().stream().max(Integer::compare).orElseThrow()).isLessThanOrEqualTo(26);
        List<Result> results = LabelRuleV1.assign(20_261_204L, loaded.pool());
        assertThat(results).hasSize(loaded.pool().size());
        Set<String> labels = new HashSet<>();
        results.stream().filter(Result::masked).forEach(r -> assertThat(labels.add(r.label())).as(r.label()).isTrue());
        assertThat(results.stream().map(Result::publicId).distinct().count()).isEqualTo(results.size());
    }

    @Test
    void noLabelEqualsPoolNameOrTicker() throws IOException {
        Loaded loaded = load();
        for (long seed : new long[] {1L, 20_261_204L, -7L}) {
            for (Result r : LabelRuleV1.assign(seed, loaded.pool())) {
                if (r.masked()) {
                    assertThat(loaded.realTexts()).as(r.label()).doesNotContain(r.label());
                    // no real asset name or ticker is a part of a label either, except a group name, which labels are built from
                    assertThat(loaded.realTexts().stream().filter(t -> t.length() >= 3 && r.label().contains(t)))
                            .as(r.label()).allMatch(t -> r.label().contains(t) && isGroupName(t));
                }
            }
        }
    }

    private static boolean isGroupName(String text) {
        try {
            return rows("asset_group.csv").stream().anyMatch(g -> g[1].equals(text));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void labelsPassDenylist() throws IOException {
        List<String> deny = new FeedTemplateCatalog().denyWords();
        assertThat(deny).isNotEmpty();
        for (Result r : LabelRuleV1.assign(20_261_204L, load().pool())) {
            if (r.masked()) {
                assertThat(deny).as(r.label()).noneMatch(word -> r.label().contains(word));
                assertThat(r.label()).doesNotContainPattern("[0-9]");
            }
        }
    }
}

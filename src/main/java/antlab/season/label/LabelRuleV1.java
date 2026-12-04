package antlab.season.label;

import antlab.asset.AssetType;
import antlab.asset.Market;
import antlab.asset.Position;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.TreeMap;

/**
 * Label rule {@code lbl-v1} (INT-01, PLAN 4.17). A stock gets "market word + group name + position word + letter"
 * (for example "미국 반도체 공격수 A"); an ETF keeps its name and gets no label. Every pool asset gets a season-local
 * id in [1,000,000, 9,999,999]. Letters and ids come from one stream derived from the season seed, separate from the
 * path draw, so labels never change the path and the same seed and pool give the same labels and ids.
 */
public final class LabelRuleV1 {

    public static final String VERSION = "lbl-v1";
    public static final int FIRST_PUBLIC_ID = 1_000_000;
    public static final int LAST_PUBLIC_ID = 9_999_999;

    /** "lbl-v1" as ASCII bytes; mixed into the seed so the stream differs from every other draw of the seed. */
    static final long LABEL_STREAM = 0x6C626C2D7631L;
    static final int MAX_LABEL_LENGTH = 60;
    private static final int LETTERS = 26;

    /** A pool asset as the rule sees it. {@code groupName} is asset_group.name; {@code position} is the base-date system position. */
    public record Input(long assetId, Market market, String ticker, AssetType assetType, String groupName,
            Position position) {
    }

    /** The outcome for one asset; {@code label} is null for an ETF. */
    public record Result(long assetId, int publicId, String label) {

        public boolean masked() {
            return label != null;
        }
    }

    private LabelRuleV1() {
    }

    /** Results in canonical order: market, then ticker, by code unit (the SQL {@code COLLATE "C"} order of ASCII codes). */
    public static List<Result> assign(long seed, List<Input> pool) {
        List<Input> canonical = new ArrayList<>(pool);
        canonical.sort(Comparator.comparing((Input i) -> i.market().name()).thenComparing(Input::ticker));
        SplittableRandom random = new SplittableRandom(seed ^ LABEL_STREAM);

        Map<Long, String> labels = new LinkedHashMap<>();
        Map<String, List<Input>> buckets = new TreeMap<>();
        for (Input input : canonical) {
            if (input.assetType() == AssetType.STOCK) {
                buckets.computeIfAbsent(bucketKey(input), k -> new ArrayList<>()).add(input);
            }
        }
        for (List<Input> bucket : buckets.values()) {
            if (bucket.size() > LETTERS) {
                throw new IllegalStateException("label bucket larger than " + LETTERS + ": " + bucketKey(bucket.get(0)));
            }
            shuffle(bucket, random);
            for (int i = 0; i < bucket.size(); i++) {
                Input input = bucket.get(i);
                String label = marketWord(input.market()) + " " + input.groupName() + " " + positionWord(input.position())
                        + " " + (char) ('A' + i);
                if (label.length() > MAX_LABEL_LENGTH) {
                    throw new IllegalStateException("label longer than " + MAX_LABEL_LENGTH + " characters");
                }
                labels.put(input.assetId(), label);
            }
        }

        Set<Integer> used = new HashSet<>();
        List<Result> out = new ArrayList<>(canonical.size());
        for (Input input : canonical) {
            int id;
            do {
                id = FIRST_PUBLIC_ID + random.nextInt(LAST_PUBLIC_ID - FIRST_PUBLIC_ID + 1);
            } while (!used.add(id));
            out.add(new Result(input.assetId(), id, labels.get(input.assetId())));
        }
        return out;
    }

    /** Fisher-Yates over the bucket, drawing from the end. */
    private static void shuffle(List<Input> bucket, SplittableRandom random) {
        for (int i = bucket.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Input swap = bucket.get(i);
            bucket.set(i, bucket.get(j));
            bucket.set(j, swap);
        }
    }

    private static String bucketKey(Input input) {
        return input.market().name() + '\u0000' + input.groupName() + '\u0000' + positionWord(input.position());
    }

    static String marketWord(Market market) {
        return switch (market) {
            case KR -> "국내";
            case US -> "미국";
        };
    }

    static String positionWord(Position position) {
        return switch (position) {
            case GOALKEEPER -> "골키퍼";
            case DEFENDER -> "수비수";
            case MIDFIELDER -> "미드필더";
            case FORWARD_TARGET, FORWARD_BREAKOUT, FORWARD_DEFENSIVE -> "공격수";
        };
    }
}

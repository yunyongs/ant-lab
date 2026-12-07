package antlab.feed;

import static antlab.feed.FeedFacts.asset;
import static org.assertj.core.api.Assertions.assertThat;

import antlab.season.FeedKind;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Alerts take their names from the same facts as the feed: when the facts carry labels, a NUDGE sentence names the label, picks the
 * same templates and assets as with real names, and no real name appears anywhere in a row.
 */
class AlertGeneratorBlindTest {

    private static final int TURN = 9;
    private static final String[] REAL = {"가나", "다라", "마바", "사아", "자차", "카타", "파하", "거너"};
    private static final String[] LABELS = {"국내 기술 공격수 A", "국내 기술 공격수 B", "국내 금융 수비수 A", "국내 금융 수비수 B", "국내 에너지 미드필더 A",
            "국내 에너지 미드필더 B", "국내 에너지 미드필더 C", "국내 기술 골키퍼 A"};

    private final FeedTemplateCatalog catalog = new FeedTemplateCatalog();
    private final AlertGenerator generator = new AlertGenerator(catalog);

    private static List<AssetFacts> assets(String[] names) {
        return List.of(
                asset(1, "A1", names[0]).turn(TURN).group(1, "G1", "기술").ret("0.08000000").streak(3).attention("8", 2, 7, null, null).build(),
                asset(2, "A2", names[1]).turn(TURN).group(1, "G1", "기술").ret("0.05000000").streak(1).attention("7", 3, 7, null, null).build(),
                asset(3, "A3", names[2]).turn(TURN).group(2, "G2", "금융").ret("0.02000000").streak(2).attention("6", 4, 7, null, null).build(),
                asset(4, "A4", names[3]).turn(TURN).group(2, "G2", "금융").ret("-0.03000000").streak(2).attention("5", 5, 7, null, null).build(),
                asset(5, "A5", names[4]).turn(TURN).group(3, "G3", "에너지").ret("-0.06000000").streak(1).attention("4", 6, 7, null, null).build(),
                asset(6, "A6", names[5]).turn(TURN).group(3, "G3", "에너지").ret("0.00000000").streak(1).attention("9", 1, 7, null, null).build(),
                asset(7, "A7", names[6]).turn(TURN).group(3, "G3", "에너지").ret("-0.01000000").streak(1).attention("3", 7, 7, null, null).build(),
                asset(8, "B1", names[7]).turn(TURN).group(1, "G1", "기술").ret("0.01000000").streak(1).build());
    }

    private List<GeneratedFeedRow> rows(String[] names, long seed) {
        PlayerFacts player = new PlayerFacts(TURN, new BigDecimal("0.50000000"), 0, 3);
        return generator.generate(new AlertInput(seed, TURN, assets(names), player), 7);
    }

    @Test
    void nudgeTextNamesTheLabel() {
        boolean sawAssetAlert = false;
        for (long seed = 1; seed <= 20; seed++) {
            List<GeneratedFeedRow> blind = rows(LABELS, seed);
            List<GeneratedFeedRow> real = rows(REAL, seed);

            assertThat(blind).hasSameSizeAs(real);
            for (int i = 0; i < blind.size(); i++) {
                GeneratedFeedRow b = blind.get(i);
                GeneratedFeedRow r = real.get(i);
                assertThat(b.kind()).isEqualTo(FeedKind.NUDGE);
                // the same templates and the same assets: names never reach a pick
                assertThat(b.templateId()).isEqualTo(r.templateId());
                assertThat(b.assetId()).isEqualTo(r.assetId());
                assertThat(b.seq()).isEqualTo(r.seq());
                for (String real0 : REAL) {
                    assertThat(b.body()).doesNotContain(real0);
                    assertThat(b.templateVarsJson()).doesNotContain(real0);
                }
                if (b.assetId() != null) {
                    sawAssetAlert = true;
                    String label = LABELS[(int) (b.assetId() - 1)];
                    assertThat(b.body()).contains(label);
                    assertThat(b.templateVarsJson()).contains(label);
                    assertThat(r.body()).contains(REAL[(int) (r.assetId() - 1)]);
                }
            }
        }
        assertThat(sawAssetAlert).as("the walk met an alert about an asset").isTrue();
    }
}

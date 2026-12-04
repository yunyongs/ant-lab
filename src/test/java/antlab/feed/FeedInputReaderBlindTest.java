package antlab.feed;

import static org.assertj.core.api.Assertions.assertThat;

import antlab.account.CashAccountRepository;
import antlab.member.MemberRepository;
import antlab.season.Season;
import antlab.season.SeasonRepository;
import antlab.support.IntegrationTest;
import antlab.support.SeasonAccountFixture;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * The feed input of a blind season: the names shown are labels (an ETF keeps its name), the focus asset is known by id, and nothing
 * canonical moves (market, ticker, ids, ranks, returns). The same hand-built season is read as real-name first, then switched to
 * blind with label rows, so any difference between the two reads is the display name and nothing else.
 */
@IntegrationTest
class FeedInputReaderBlindTest {

    private static final int TURN = 3;
    private static final String ALPHA_LABEL = "미국 가짜 그룹 공격수 A";
    private static final String BETA_LABEL = "미국 가짜 그룹 공격수 B";

    @Autowired
    JdbcClient jdbcClient;
    @Autowired
    FeedInputReader reader;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    MemberRepository members;
    @Autowired
    SeasonRepository seasons;
    @Autowired
    CashAccountRepository accounts;

    private SeasonAccountFixture fixture;
    private Season season;
    private long alpha;
    private long beta;
    private long fund;
    private final List<Long> assets = new ArrayList<>();

    @BeforeEach
    void build() {
        fixture = new SeasonAccountFixture(jdbc, members, seasons, accounts);
        season = fixture.newSeason(fixture.newMember());
        alpha = asset("알파", "STOCK");
        beta = asset("베타", "STOCK");
        fund = asset("감마 ETF", "ETF");
        long[] blocks = new long[4];
        for (int i = 1; i <= 3; i++) {
            blocks[i] = fixture.newMonthBlockId();
            jdbc.update("UPDATE month_block SET events_reviewed = TRUE WHERE id = ?", blocks[i]);
            jdbc.update("INSERT INTO season_path (season_id, turn_no, month_block_id) VALUES (?, ?, ?)", season.getId(), i, blocks[i]);
        }
        prices(alpha, 1000, 1100, 1210);
        prices(beta, 1000, 1000, 900);
        prices(fund, 1000, 1000, 1000);
        // alpha has the highest attention at turn 3, so it is the focus asset
        attention(blocks[2], alpha, "0.5");
        attention(blocks[2], beta, "0.9");
        attention(blocks[3], alpha, "0.7");
        attention(blocks[3], beta, "0.6");
    }

    @AfterEach
    void clean() {
        jdbc.update("DELETE FROM season_asset_label WHERE season_id = ?", season.getId());
        for (long asset : assets) {
            jdbc.update("DELETE FROM asset_month_attention WHERE asset_id = ?", asset);
        }
        fixture.cleanUp();
    }

    private long asset(String name, String type) {
        long id = fixture.newAssetId();
        jdbc.update("UPDATE asset SET name = ?, asset_type = ? WHERE id = ?", name, type, id);
        assets.add(id);
        return id;
    }

    private void prices(long asset, int... values) {
        for (int turn = 0; turn < values.length; turn++) {
            jdbc.update("INSERT INTO turn_price (season_id, turn_no, asset_id, price) VALUES (?, ?, ?, ?)", season.getId(), turn,
                    asset, new BigDecimal(values[turn]).setScale(4));
        }
    }

    private void attention(long block, long asset, String value) {
        jdbc.update("INSERT INTO asset_month_attention (asset_id, month_block_id, window_months, attention_z, streak, attention_index)"
                + " VALUES (?, ?, 6, 0.5, 1, ?)", asset, block, new BigDecimal(value).setScale(8));
    }

    private void makeBlind() {
        jdbc.update("UPDATE season SET name_mode = 'BLIND', label_rule_version = 'lbl-v1' WHERE id = ?", season.getId());
        label(alpha, 1_000_001, ALPHA_LABEL);
        label(beta, 1_000_002, BETA_LABEL);
        label(fund, 1_000_003, null);
    }

    private void label(long asset, int publicId, String label) {
        jdbc.update("INSERT INTO season_asset_label (season_id, asset_id, public_id, label, masked) VALUES (?, ?, ?, ?, ?)",
                season.getId(), asset, publicId, label, label != null);
    }

    private List<AssetFacts> read() {
        Map<Long, BigDecimal> current = new LinkedHashMap<>();
        current.put(alpha, new BigDecimal("1331"));
        current.put(beta, new BigDecimal("990"));
        current.put(fund, new BigDecimal("1000"));
        return reader.readAssets(season.getId(), TURN, current, true);
    }

    private static AssetFacts fact(List<AssetFacts> facts, long id) {
        return facts.stream().filter(a -> a.assetId() == id).findFirst().orElseThrow();
    }

    @Test
    void maskedAssetGetsLabel() {
        makeBlind();

        List<AssetFacts> facts = read();

        assertThat(fact(facts, alpha).name()).isEqualTo(ALPHA_LABEL);
        assertThat(fact(facts, beta).name()).isEqualTo(BETA_LABEL);
        assertThat(facts).extracting(AssetFacts::name).doesNotContain("알파", "베타");
    }

    @Test
    void etfKeepsName() {
        makeBlind();

        assertThat(fact(read(), fund).name()).isEqualTo("감마 ETF");
    }

    @Test
    void focusNameIsLabel() {
        makeBlind();

        List<AssetFacts> facts = read();

        assertThat(facts).allSatisfy(a -> {
            assertThat(a.focusName()).isEqualTo(ALPHA_LABEL);
            assertThat(a.focusAssetId()).isEqualTo(alpha);
        });
    }

    @Test
    void candidateKeysStayCanonical() {
        List<AssetFacts> real = read();
        assertThat(fact(real, alpha).name()).as("the same season as real-name").isEqualTo("알파");
        makeBlind();

        List<AssetFacts> blind = read();

        assertThat(blind).hasSameSizeAs(real);
        for (AssetFacts r : real) {
            AssetFacts b = fact(blind, r.assetId());
            assertThat(b.market()).isEqualTo(r.market());
            assertThat(b.ticker()).isEqualTo(r.ticker());
            assertThat(b).as("only the shown names differ for " + r.ticker())
                    .isEqualTo(new AssetFacts(r.asOfTurn(), r.assetId(), r.market(), r.ticker(), b.name(), r.groupId(), r.groupCode(),
                            r.groupName(), r.ret(), r.prevRet(), r.streak(), r.attention(), r.attentionRank(), r.attentionN(),
                            r.prevAttention(), r.prevAttentionRank(), r.prevStoryDirection(), r.prevEchoRepeat(), b.focusName(),
                            r.focusAssetId()));
        }
        // the keys a template pick hashes are market:ticker, so the same seed picks the same templates in both modes
        assertThat(blind.stream().map(a -> a.market() + ":" + a.ticker()).toList())
                .isEqualTo(real.stream().map(a -> a.market() + ":" + a.ticker()).toList());
    }
}

package antlab.api.season;

import static antlab.api.season.SeasonIdRoutes.get;
import static antlab.api.season.SeasonIdRoutes.json;
import static antlab.api.season.SeasonIdRoutes.post;
import static org.assertj.core.api.Assertions.assertThat;

import antlab.asset.Position;
import antlab.scoring.SeasonMeasuredPositions;
import antlab.scoring.SeasonReportService;
import antlab.scoring.SeasonReportSources;
import antlab.scoring.SeasonReportSources.AssetKey;
import antlab.season.SeasonRepository;
import antlab.support.IntegrationTest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.JsonNode;

/** The reveal of the review: absent before the season is finished, complete after, and null for a real-name season. */
@IntegrationTest
@Sql(scripts = {"/fixtures/cleanup_season_start.sql", "/fixtures/history_pool.sql", "/fixtures/replay_months.sql",
        "/fixtures/turn_returns.sql"})
@Sql(scripts = "/fixtures/cleanup_season_start.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class SeasonReviewBlindTest {

    private static final String BODY = """
            {"riskLimit": "-0.20", "formation": {"goalkeeper": 10, "defender": 30, "midfielder": 30, "forward": 30},
             "pathLength": 12%s}""";

    @Autowired
    MockMvcTester mvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    SeasonRepository seasons;
    @Autowired
    SeasonReportService reportService;
    @Autowired
    PlatformTransactionManager tx;

    private long start(boolean blind) throws Exception {
        MockHttpServletResponse r = post(mvc, "/api/v1/seasons", BODY.formatted(blind ? ", \"nameMode\": \"BLIND\"" : ""));
        assertThat(r.getStatus()).as(r.getContentAsString()).isEqualTo(201);
        return json(r).get("id").asLong();
    }

    private long publicId(long season, String ticker) {
        return jdbc.queryForObject("SELECT l.public_id FROM season_asset_label l JOIN asset a ON a.id = l.asset_id "
                + "WHERE l.season_id = ? AND a.ticker = ?", Long.class, season, ticker);
    }

    private void finish(long season, int from) throws Exception {
        for (int turn = from; turn < 12; turn++) {
            assertThat(post(mvc, "/api/v1/seasons/" + season + "/turns", "{\"expectedTurnNo\": " + turn + "}").getStatus())
                    .isEqualTo(201);
        }
    }

    @Test
    void revealAbsentBefore409() throws Exception {
        long season = start(true);
        SeasonIdRoutes.play(mvc, season, t -> publicId(season, t));

        MockHttpServletResponse r = get(mvc, "/api/v1/seasons/" + season + "/review");

        assertThat(r.getStatus()).isEqualTo(409);
        assertThat(json(r).get("code").asString()).isEqualTo("SEASON_NOT_FINISHED");
        assertThat(r.getContentAsString()).doesNotContain("assetReveal").doesNotContain("가짜 반도체").doesNotContain("가짜 미국 주식")
                .doesNotContain("000660").doesNotContain("BRK.B");
    }

    @Test
    void revealCompleteAfterFinish() throws Exception {
        long season = start(true);
        SeasonIdRoutes.play(mvc, season, t -> publicId(season, t));
        finish(season, 3);

        JsonNode review = json(get(mvc, "/api/v1/seasons/" + season + "/review"));

        JsonNode reveal = review.get("assetReveal");
        assertThat(reveal.isArray()).isTrue();
        List<Map<String, Object>> expected = jdbc.queryForList("""
                SELECT l.public_id AS asset_id, l.label, a.market, a.ticker, a.name
                FROM season_asset_label l JOIN asset a ON a.id = l.asset_id
                WHERE l.season_id = ? AND l.masked ORDER BY l.label COLLATE "C\"""", season);
        assertThat(expected).as("the two stocks of the pool, not the ETFs").hasSize(2);
        List<Map<String, Object>> actual = new ArrayList<>();
        for (JsonNode e : reveal) {
            assertThat(e.propertyNames()).containsExactlyInAnyOrder("assetId", "label", "market", "ticker", "name",
                    "labelPosition", "seasonPosition");
            String fromDb = jdbc.queryForObject("""
                    SELECT p.system_position FROM asset_position p JOIN season s ON s.base_date = p.base_date
                    JOIN season_asset_label l ON l.season_id = s.id AND l.asset_id = p.asset_id
                    WHERE s.id = ? AND l.public_id = ?""", String.class, season, e.get("assetId").asLong());
            assertThat(e.get("labelPosition").asString()).as("the base-date system position the label was built from")
                    .isEqualTo(fromDb);
            assertThat(e.has("seasonPosition")).as("the key is there, null or a position").isTrue();
            actual.add(Map.of("asset_id", e.get("assetId").asLong(), "label", e.get("label").asString(), "market",
                    e.get("market").asString(), "ticker", e.get("ticker").asString(), "name", e.get("name").asString()));
        }
        assertThat(actual).hasSize(2);
        for (int i = 0; i < 2; i++) {
            assertThat(((Number) actual.get(i).get("asset_id")).longValue()).isEqualTo(((Number) expected.get(i).get("asset_id")).longValue());
            assertThat(actual.get(i).get("label")).isEqualTo(expected.get(i).get("label"));
            assertThat(actual.get(i).get("market")).isEqualTo(expected.get(i).get("market"));
            assertThat(actual.get(i).get("ticker")).isEqualTo(expected.get(i).get("ticker"));
            assertThat(actual.get(i).get("name")).isEqualTo(expected.get(i).get("name"));
        }
        assertThat(actual).extracting(m -> (String) m.get("ticker")).containsExactlyInAnyOrder("000660", "BRK.B");
        assertThat(actual).extracting(m -> (String) m.get("label")).isSorted();
    }

    /** The analysis names assets as MARKET:TICKER; that is allowed only because it is held until the season is finished. */
    @Test
    void analysisAndReportAreRefusedWhileABlindSeasonRuns() throws Exception {
        long season = start(true);
        SeasonIdRoutes.play(mvc, season, t -> publicId(season, t));

        for (String route : List.of("/report/analysis", "/report", "/score")) {
            MockHttpServletResponse r = get(mvc, "/api/v1/seasons/" + season + route);
            assertThat(r.getStatus()).as(route).isEqualTo(409);
            assertThat(json(r).get("code").asString()).as(route).isEqualTo("SEASON_NOT_FINISHED");
            assertThat(r.getContentAsString()).as(route).doesNotContain("000660").doesNotContain("BRK.B").doesNotContain("가짜 미국 주식");
        }
    }

    @Test
    void realSeasonRevealNull() throws Exception {
        long season = start(false);
        SeasonIdRoutes.play(mvc, season, t -> jdbc.queryForObject("SELECT id FROM asset WHERE ticker = ?", Long.class, t));
        finish(season, 3);

        JsonNode review = json(get(mvc, "/api/v1/seasons/" + season + "/review"));

        assertThat(review.has("assetReveal")).as("the key is there").isTrue();
        assertThat(review.get("assetReveal").isNull()).isTrue();
    }

    /**
     * Gives the months of the season's path market-like returns the pool can judge: the two ETFs swing 3 % up and down, the two
     * stocks swing twice and half as much. The fixture's own months are too even to judge, so without this the parity would only compare nulls.
     */
    private void makeTheMonthsJudgeable(long season) {
        jdbc.update("""
                UPDATE asset_month_return r
                SET local_return = (CASE WHEN sp.turn_no % 2 = 1 THEN 1 ELSE -1 END)
                    * (CASE a.ticker WHEN '000660' THEN 0.06 WHEN 'BRK.B' THEN 0.015 ELSE 0.03 END)
                FROM season_path sp, asset a
                WHERE sp.season_id = ? AND r.month_block_id = sp.month_block_id AND a.id = r.asset_id""", season);
        jdbc.update("UPDATE fx_month SET fx_change = 0 WHERE month_block_id IN (SELECT month_block_id FROM season_path WHERE season_id = ?)",
                season);
    }

    /** One rule for two readers: the review's season position is the position the report calculator measures from the same sources. */
    @Test
    void seasonPositionEqualsWhatTheReportMeasures() throws Exception {
        long season = start(true);
        SeasonIdRoutes.play(mvc, season, t -> publicId(season, t));
        finish(season, 3);
        makeTheMonthsJudgeable(season);

        JsonNode reveal = json(get(mvc, "/api/v1/seasons/" + season + "/review")).get("assetReveal");

        TransactionTemplate readOnly = new TransactionTemplate(tx);
        readOnly.setReadOnly(true);
        readOnly.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        Map<AssetKey, Position> measured = readOnly.execute(status -> {
            SeasonReportSources src = reportService.sources(seasons.findById(season).orElseThrow());
            return SeasonMeasuredPositions.measure(src.poolReturns(), src.season().currentTurnNo());
        });
        assertThat(measured.get(new AssetKey("KR", "000660"))).as("measurable now").isNotNull();
        int judged = 0;
        for (JsonNode e : reveal) {
            AssetKey key = new AssetKey(e.get("market").asString(), e.get("ticker").asString());
            Position expected = measured.get(key);
            if (expected == null) {
                assertThat(e.get("seasonPosition").isNull()).as(key.toString()).isTrue();
            } else {
                judged++;
                assertThat(e.get("seasonPosition").asString()).as(key.toString()).isEqualTo(expected.name());
            }
        }
        assertThat(judged).as("both revealed stocks carry a non-null season position").isEqualTo(2);
    }
}

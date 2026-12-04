package antlab.api.season;

import static antlab.api.season.SeasonIdRoutes.collectAssetIds;
import static antlab.api.season.SeasonIdRoutes.get;
import static antlab.api.season.SeasonIdRoutes.json;
import static antlab.api.season.SeasonIdRoutes.post;
import static org.assertj.core.api.Assertions.assertThat;

import antlab.season.SeedGenerator;
import antlab.support.IntegrationTest;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.JsonNode;

/**
 * A blind season on the synthetic pool, driven through start, team building (orders and quotes), a lineup change and three turns
 * with ranking, contribution, holdings and prices: every asset id in every response is one of the season's own ids, and none is a
 * real asset id. A real id sent by the client is answered like an asset that is not in the pool.
 */
@IntegrationTest
@Sql(scripts = {"/fixtures/cleanup_season_start.sql", "/fixtures/history_pool.sql", "/fixtures/replay_months.sql",
        "/fixtures/turn_returns.sql"})
@Sql(scripts = "/fixtures/cleanup_season_start.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class BlindSeasonIdLeakTest {

    private static final String BLIND = """
            {"riskLimit": "-0.20", "formation": {"goalkeeper": 10, "defender": 30, "midfielder": 30, "forward": 30},
             "nameMode": "BLIND", "pathLength": 12}""";

    /** A fixed seed makes the premise of the order checks (public id order differs from real id order) a fact, not a chance. */
    @TestConfiguration
    static class FixedSeed {
        @Bean
        @Primary
        SeedGenerator fixedSeed() {
            return () -> 20_261_204L;
        }
    }

    @Autowired
    MockMvcTester mvc;
    @Autowired
    JdbcTemplate jdbc;

    private long startBlind() throws Exception {
        MockHttpServletResponse r = post(mvc, "/api/v1/seasons", BLIND);
        assertThat(r.getStatus()).as(r.getContentAsString()).isEqualTo(201);
        return json(r).get("id").asLong();
    }

    private long publicId(long season, String ticker) {
        return jdbc.queryForObject("SELECT l.public_id FROM season_asset_label l JOIN asset a ON a.id = l.asset_id "
                + "WHERE l.season_id = ? AND a.ticker = ?", Long.class, season, ticker);
    }

    @Test
    void everyAssetIdInEveryResponseIsTheSeasonsOwn() throws Exception {
        long season = startBlind();
        Set<Long> own = new HashSet<>(jdbc.queryForList("SELECT public_id FROM season_asset_label WHERE season_id = ?",
                Long.class, season));
        Set<Long> real = new HashSet<>(jdbc.queryForList("SELECT id FROM asset", Long.class));

        SeasonIdRoutes.Played played = SeasonIdRoutes.play(mvc, season, t -> publicId(season, t));

        List<Long> seen = new ArrayList<>();
        for (int i = 0; i < played.responses().size(); i++) {
            List<Long> ids = new ArrayList<>();
            collectAssetIds(played.responses().get(i), ids);
            assertThat(ids).as("ids of response %d (%s)", i, played.routes().get(i)).isSubsetOf(own).doesNotContainAnyElementsOf(real);
            seen.addAll(ids);
        }
        assertThat(seen).as("the walk reached ids").hasSizeGreaterThan(40);
        assertThat(new HashSet<>(seen)).as("every pool asset showed up under its own id").containsExactlyInAnyOrderElementsOf(own);
        Map<Long, Long> toReal = new java.util.HashMap<>();
        jdbc.query("SELECT public_id, asset_id FROM season_asset_label WHERE season_id = ?",
                rs -> {
                    toReal.put(rs.getLong(1), rs.getLong(2));
                }, season);
        assertThat(SeasonIdRoutes.verifyRows(played, toReal::get, jdbc, season)).as("feed rows compared with turn_feed").isPositive();
        List<Long> inRealOrder = jdbc.queryForList("SELECT l.public_id FROM season_asset_label l WHERE l.season_id = ? "
                + "ORDER BY l.asset_id", Long.class, season);
        assertThat(inRealOrder).as("premise: this seed's ids do not follow the real id order").isNotEqualTo(
                inRealOrder.stream().sorted().toList());
        // prices and holdings of a blind season are listed by season-scoped id, never in the order of the real ids
        for (int i = 0; i < played.responses().size(); i++) {
            if (played.routes().get(i).startsWith("prices")) {
                List<Long> ids = new ArrayList<>();
                collectAssetIds(played.responses().get(i), ids);
                assertThat(ids).isSorted();
            }
        }
    }

    @Test
    void aRealAssetIdIsNotInThePoolOfABlindSeason() throws Exception {
        long season = startBlind();
        long realId = jdbc.queryForObject("SELECT id FROM asset WHERE ticker = '000660'", Long.class);
        String base = "/api/v1/seasons/" + season;
        String order = "{\"expectedTurnNo\": 0, \"side\": \"BUY\", \"assetId\": " + realId
                + ", \"quantity\": 1, \"declaredPosition\": \"FORWARD_BREAKOUT\"}";

        for (String uri : List.of(base + "/orders", base + "/orders/quote")) {
            MockHttpServletResponse r = post(mvc, uri, order);
            assertThat(r.getStatus()).as(uri).isEqualTo(422);
            assertThat(json(r).get("code").asString()).as(uri).isEqualTo("ASSET_NOT_IN_POOL");
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orders WHERE season_id = ?", Long.class, season)).isZero();
        // an unknown season id is the same, and the season's own id still works
        MockHttpServletResponse unknown = post(mvc, base + "/orders", order.replace(String.valueOf(realId), "1999999"));
        assertThat(json(unknown).get("code").asString()).isEqualTo("ASSET_NOT_IN_POOL");
        MockHttpServletResponse own = post(mvc, base + "/orders", order.replace(String.valueOf(realId),
                String.valueOf(publicId(season, "000660"))));
        assertThat(own.getStatus()).as(own.getContentAsString()).isEqualTo(201);
        assertThat(jdbc.queryForObject("SELECT asset_id FROM orders WHERE season_id = ?", Long.class, season)).isEqualTo(realId);
    }

    @Test
    void aRealAssetIdIsNotHeldInALineupChangeOfABlindSeason() throws Exception {
        long season = startBlind();
        String base = "/api/v1/seasons/" + season;
        SeasonIdRoutes.play(mvc, season, t -> publicId(season, t));
        long realId = jdbc.queryForObject("SELECT id FROM asset WHERE ticker = '069500'", Long.class);

        MockHttpServletResponse r = post(mvc, base + "/lineup-changes", "{\"expectedTurnNo\": 3, \"assetId\": " + realId
                + ", \"declaredPosition\": \"MIDFIELDER\"}");

        assertThat(r.getStatus()).isEqualTo(422);
        assertThat(json(r).get("code").asString()).isEqualTo("INSUFFICIENT_HOLDING");
    }

    @Test
    void theFinishedSeasonReviewKeepsTheSameIds() throws Exception {
        long season = startBlind();
        SeasonIdRoutes.play(mvc, season, t -> publicId(season, t));
        Set<Long> real = new HashSet<>(jdbc.queryForList("SELECT id FROM asset", Long.class));
        for (int turn = 3; turn < 12; turn++) {
            assertThat(post(mvc, "/api/v1/seasons/" + season + "/turns", "{\"expectedTurnNo\": " + turn + "}").getStatus())
                    .isEqualTo(201);
        }

        JsonNode review = json(get(mvc, "/api/v1/seasons/" + season + "/review"));

        Set<Long> own = new HashSet<>(jdbc.queryForList("SELECT public_id FROM season_asset_label WHERE season_id = ?",
                Long.class, season));
        List<Long> ids = new ArrayList<>();
        collectAssetIds(review, ids);
        assertThat(ids).as("the review lists feed items about assets").isNotEmpty().isSubsetOf(own)
                .doesNotContainAnyElementsOf(real);
        Map<Long, Long> toReal = new java.util.HashMap<>();
        jdbc.query("SELECT public_id, asset_id FROM season_asset_label WHERE season_id = ?",
                rs -> {
                    toReal.put(rs.getLong(1), rs.getLong(2));
                }, season);
        for (JsonNode turn : review.get("turns")) {
            for (JsonNode item : turn.get("feed")) {
                Long dbAsset = jdbc.queryForObject("SELECT asset_id FROM turn_feed WHERE season_id = ? AND turn_no = ? AND seq = ?",
                        Long.class, season, turn.get("turnNo").asInt(), item.get("seq").asInt());
                if (item.get("assetId").isNull()) {
                    assertThat(dbAsset).isNull();
                } else {
                    assertThat(toReal.get(item.get("assetId").asLong())).isEqualTo(dbAsset);
                }
            }
        }
    }
}

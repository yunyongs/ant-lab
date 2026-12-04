package antlab.api.season;

import static antlab.api.season.SeasonIdRoutes.get;
import static antlab.api.season.SeasonIdRoutes.json;
import static antlab.api.season.SeasonIdRoutes.post;
import static org.assertj.core.api.Assertions.assertThat;

import antlab.support.IntegrationTest;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.JsonNode;

/**
 * Orders and quotes of a blind season with every origin (FEED, ALERT, RANKING, DIRECT) and a SELL: the client uses the ids it was
 * shown, a real id or an id the season never made is refused like an asset outside the pool, and a refusal changes no order, ledger
 * row, holding or balance. With an origin, the origin check comes first (as before), so it answers SOURCE_NOT_VISIBLE.
 */
@IntegrationTest
@Sql(scripts = {"/fixtures/cleanup_season_start.sql", "/fixtures/history_pool.sql", "/fixtures/replay_months.sql",
        "/fixtures/turn_returns.sql"})
@Sql(scripts = "/fixtures/cleanup_season_start.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class BlindSeasonOrderSourceTest {

    private static final String BLIND = """
            {"riskLimit": "-0.20", "formation": {"goalkeeper": 10, "defender": 30, "midfielder": 30, "forward": 30},
             "nameMode": "BLIND", "pathLength": 12}""";
    private static final int TURN = 3;

    @Autowired
    MockMvcTester mvc;
    @Autowired
    JdbcTemplate jdbc;

    private long season;
    private String base;

    private long publicId(String ticker) {
        return jdbc.queryForObject("SELECT l.public_id FROM season_asset_label l JOIN asset a ON a.id = l.asset_id "
                + "WHERE l.season_id = ? AND a.ticker = ?", Long.class, season, ticker);
    }

    private long realId(String ticker) {
        return jdbc.queryForObject("SELECT id FROM asset WHERE ticker = ?", Long.class, ticker);
    }

    /** An id the season did not make: the first one from the public range that is not in the season's set. */
    private long unknownId() {
        Set<Long> own = new HashSet<>(jdbc.queryForList("SELECT public_id FROM season_asset_label WHERE season_id = ?",
                Long.class, season));
        long id = 1_000_000;
        while (own.contains(id)) {
            id++;
        }
        return id;
    }

    private void plant(int seq, String kind, String ticker) {
        jdbc.update("INSERT INTO turn_feed (season_id, turn_no, seq, kind, asset_id, template_id, body) "
                + "VALUES (?, ?, ?, ?, ?, 'TEST_ROW', 'test row')", season, TURN, seq, kind, realId(ticker));
    }

    private static String source(String kind, int seq) {
        return "{\"kind\":\"" + kind + "\",\"feedTurnNo\":" + TURN + ",\"feedSeq\":" + seq + "}";
    }

    private static String body(String side, long asset, int quantity, String source) {
        return "{\"expectedTurnNo\": " + TURN + ", \"side\": \"" + side + "\", \"assetId\": " + asset + ", \"quantity\": "
                + quantity + (source == null ? "" : ", \"source\": " + source) + "}";
    }

    private Map<String, Object> state() {
        return Map.of("orders", jdbc.queryForObject("SELECT count(*) FROM orders WHERE season_id = ?", Long.class, season),
                "ledger", jdbc.queryForObject("SELECT count(*) FROM cash_ledger WHERE season_id = ?", Long.class, season),
                "holdings", jdbc.queryForObject("SELECT coalesce(sum(quantity), 0) FROM holding WHERE season_id = ?", Long.class,
                        season),
                "cash", jdbc.queryForObject("SELECT balance FROM cash_account WHERE season_id = ?", BigDecimal.class, season)
                        .toPlainString());
    }

    /** Quote and order both refuse with the code, and nothing is written. */
    private void refusedEverywhere(String requestBody, String code) throws Exception {
        Map<String, Object> before = state();
        for (String route : List.of("/orders/quote", "/orders")) {
            MockHttpServletResponse r = post(mvc, base + route, requestBody);
            assertThat(r.getStatus()).as(route + " " + r.getContentAsString()).isEqualTo(422);
            assertThat(json(r).get("code").asString()).as(route).isEqualTo(code);
        }
        assertThat(state()).as("a refused order changes nothing").isEqualTo(before);
    }

    private JsonNode accepted(String requestBody, long shownAsset, String expectedSource, String side) throws Exception {
        MockHttpServletResponse quote = post(mvc, base + "/orders/quote", requestBody);
        assertThat(quote.getStatus()).as(quote.getContentAsString()).isEqualTo(200);
        MockHttpServletResponse r = post(mvc, base + "/orders", requestBody);
        assertThat(r.getStatus()).as(r.getContentAsString()).isEqualTo(201);
        JsonNode order = json(r);
        assertThat(order.get("assetId").asLong()).isEqualTo(shownAsset);
        Map<String, Object> row = jdbc.queryForMap("SELECT source, side, asset_id FROM orders WHERE id = ?",
                order.get("orderId").asLong());
        assertThat(row).containsEntry("source", expectedSource).containsEntry("side", side);
        assertThat(((Number) row.get("asset_id")).longValue()).as("stored under the real id").isIn(
                List.of(realId("000660"), realId("069500"), realId("SPY"), realId("BRK.B")));
        return order;
    }

    @Test
    void everyOriginAndASellUseTheSeasonsIdsAndRefusalsChangeNothing() throws Exception {
        MockHttpServletResponse start = post(mvc, "/api/v1/seasons", BLIND);
        season = json(start).get("id").asLong();
        base = "/api/v1/seasons/" + season;
        SeasonIdRoutes.play(mvc, season, this::publicId);
        plant(90, "RISE", "000660");
        plant(91, "NUDGE", "000660");
        plant(92, "RISE", "069500");
        long stock = publicId("000660");
        long fund = publicId("069500");
        long real = realId("000660");
        long unknown = unknownId();
        assertThat(unknown).isNotIn(stock, fund, publicId("SPY"), publicId("BRK.B"));

        // refusals first: a real id and an unknown id, without an origin and with each origin
        for (long wrong : new long[] {real, unknown}) {
            refusedEverywhere(body("BUY", wrong, 1, null), "ASSET_NOT_IN_POOL");
            refusedEverywhere(body("SELL", wrong, 1, null), "ASSET_NOT_IN_POOL");
            refusedEverywhere(body("BUY", wrong, 1, source("FEED", 90)), "SOURCE_NOT_VISIBLE");
            refusedEverywhere(body("BUY", wrong, 1, source("ALERT", 91)), "SOURCE_NOT_VISIBLE");
            refusedEverywhere(body("BUY", wrong, 1, "{\"kind\":\"RANKING\"}"), "SOURCE_NOT_VISIBLE");
            MockHttpServletResponse lineup = post(mvc, base + "/lineup-changes", "{\"expectedTurnNo\": " + TURN + ", \"assetId\": "
                    + wrong + ", \"declaredPosition\": \"MIDFIELDER\"}");
            assertThat(lineup.getStatus()).isEqualTo(422);
            assertThat(json(lineup).get("code").asString()).isEqualTo("INSUFFICIENT_HOLDING");
        }
        // a feed item of another asset does not start an order on this asset, even with the right id
        refusedEverywhere(body("BUY", fund, 1, source("FEED", 90)), "SOURCE_NOT_VISIBLE");

        // accepted: FEED, ALERT, RANKING, then a SELL started from a FEED item
        accepted(body("BUY", stock, 1, source("FEED", 90)), stock, "FEED", "BUY");
        accepted(body("BUY", stock, 1, source("ALERT", 91)), stock, "ALERT", "BUY");
        JsonNode ranking = json(get(mvc, base + "/turns/" + TURN + "/ranking"));
        Long ranked = null;
        for (String list : List.of("gainers", "losers", "attention", "risingStreaks", "fallingStreaks")) {
            for (JsonNode row : ranking.get(list)) {
                ranked = row.get("assetId").asLong();
            }
        }
        assertThat(ranked).as("the ranking board names an asset").isNotNull();
        String ticker = jdbc.queryForObject("SELECT a.ticker FROM season_asset_label l JOIN asset a ON a.id = l.asset_id "
                + "WHERE l.season_id = ? AND l.public_id = ?", String.class, season, ranked);
        accepted(body("BUY", ranked, 1, "{\"kind\":\"RANKING\"}"), ranked, "RANKING", "BUY");
        accepted(body("SELL", fund, 1, source("FEED", 92)), fund, "FEED", "SELL");
        assertThat(ticker).isNotNull();
        assertThat(jdbc.queryForList("SELECT source FROM orders WHERE season_id = ? AND turn_no = ? ORDER BY id", String.class,
                season, TURN)).containsExactly("FEED", "ALERT", "RANKING", "FEED");
    }
}

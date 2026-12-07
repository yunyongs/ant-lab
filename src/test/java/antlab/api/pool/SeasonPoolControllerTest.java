package antlab.api.pool;

import static antlab.api.agentrunner.AgentRunnerSupport.OWNER_ID;
import static antlab.api.agentrunner.AgentRunnerSupport.ensureOwner;
import static antlab.support.DefaultBearerConfig.ANONYMOUS;
import static org.assertj.core.api.Assertions.assertThat;

import antlab.support.IntegrationTest;
import antlab.support.TestTokens;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** GET /api/v1/seasons/{id}/pool on the synthetic fixture pool (4 assets): both modes, rounding, ownership. */
@IntegrationTest
@Transactional
@Sql({"/fixtures/history_pool.sql", "/fixtures/replay_months.sql"})
class SeasonPoolControllerTest {

    private static final String BODY = """
            {"riskLimit": "-0.20", "formation": {"goalkeeper": 10, "defender": 30, "midfielder": 30, "forward": 30}%s}""";

    @Autowired
    MockMvcTester mvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    TestTokens tokens;

    @BeforeEach
    void owner() {
        ensureOwner(jdbc);
    }

    private static JsonNode json(MockHttpServletResponse r) throws Exception {
        return JsonMapper.shared().readTree(r.getContentAsString());
    }

    private long start(boolean blind) throws Exception {
        MockHttpServletResponse r = mvc.post().uri("/api/v1/seasons").contentType(MediaType.APPLICATION_JSON)
                .content(BODY.formatted(blind ? ", \"nameMode\": \"BLIND\"" : "")).exchange().getResponse();
        assertThat(r.getStatus()).as(r.getContentAsString()).isEqualTo(201);
        return json(r).get("id").asLong();
    }

    private MockHttpServletResponse pool(long season) {
        return mvc.get().uri("/api/v1/seasons/" + season + "/pool").exchange().getResponse();
    }

    private static JsonNode byTicker(JsonNode assets, String ticker) {
        for (JsonNode a : assets) {
            if (!a.get("ticker").isNull() && a.get("ticker").asString().equals(ticker)) {
                return a;
            }
        }
        throw new AssertionError("no asset " + ticker);
    }

    @Test
    void realSeasonPoolEqualsGlobalPoolPlusMaskedFalse() throws Exception {
        long season = start(false);

        MockHttpServletResponse seasonPool = pool(season);
        MockHttpServletResponse global = mvc.get().uri("/api/v1/pool").exchange().getResponse();

        assertThat(seasonPool.getStatus()).isEqualTo(200);
        JsonNode body = json(seasonPool);
        assertThat(body.get("nameMode").asString()).isEqualTo("REAL");
        List<JsonNode> expected = new ArrayList<>();
        json(global).get("assets").forEach(a -> expected.add(((ObjectNode) a.deepCopy()).put("masked", false)));
        List<JsonNode> actual = new ArrayList<>();
        body.get("assets").forEach(actual::add);
        assertThat(actual).isEqualTo(expected).hasSize(4);
    }

    @Test
    void blindSeasonPoolHidesNameAndTicker() throws Exception {
        long season = start(true);

        MockHttpServletResponse r = pool(season);

        assertThat(r.getStatus()).isEqualTo(200);
        JsonNode body = json(r);
        assertThat(body.get("nameMode").asString()).isEqualTo("BLIND");
        JsonNode assets = body.get("assets");
        assertThat(assets).hasSize(4);
        Set<Long> realIds = new HashSet<>(jdbc.queryForList("SELECT id FROM asset", Long.class));
        Set<Long> publicIds = new HashSet<>(jdbc.queryForList("SELECT public_id FROM season_asset_label WHERE season_id = ?",
                Long.class, season));
        for (JsonNode a : assets) {
            assertThat(a.get("assetId").asLong()).isIn(publicIds).isNotIn(realIds).isGreaterThanOrEqualTo(1_000_000L);
        }
        String text = r.getContentAsString();
        assertThat(text).doesNotContain("가짜 미국 주식").doesNotContain("\"000660\"").doesNotContain("BRK.B");

        List<JsonNode> masked = new ArrayList<>();
        assets.forEach(a -> {
            if (a.get("masked").asBoolean()) {
                masked.add(a);
            }
        });
        assertThat(masked).hasSize(2);
        for (JsonNode a : masked) {
            assertThat(a.get("ticker").isNull()).isTrue();
            assertThat(a.get("assetType").asString()).isEqualTo("STOCK");
            assertThat(a.get("name").asString()).matches("^(국내|미국) .+ (골키퍼|수비수|미드필더|공격수) [A-Z]$");
        }
        // an ETF keeps its name and ticker
        JsonNode spy = byTicker(assets, "SPY");
        assertThat(spy.get("name").asString()).isEqualTo("가짜 미국 ETF");
        assertThat(spy.get("masked").asBoolean()).isFalse();
        // order: market, group name, position, shown name — KR first, then US
        List<String> markets = new ArrayList<>();
        assets.forEach(a -> markets.add(a.get("market").asString()));
        assertThat(markets).containsExactly("KR", "KR", "US", "US");
    }

    @Test
    void blindIndicatorsRoundedToTwoDecimals() throws Exception {
        jdbc.update("""
                UPDATE asset_position SET up_participation = 1.52345678, down_participation = 1.31555555,
                    volatility = 0.12999999, max_drawdown = -0.48005000
                WHERE asset_id = (SELECT id FROM asset WHERE ticker = '000660') AND base_date = DATE '2026-01-02'""");
        jdbc.update("""
                UPDATE asset_position SET up_participation = 0.98765432 WHERE asset_id = (SELECT id FROM asset WHERE ticker = 'SPY')
                AND base_date = DATE '2026-01-02'""");
        long blind = start(true);
        long real = start(false);

        JsonNode blindAssets = json(pool(blind)).get("assets");
        JsonNode stock = null;
        for (JsonNode a : blindAssets) {
            if (a.get("masked").asBoolean() && a.get("market").asString().equals("KR")) {
                stock = a;
            }
        }
        assertThat(stock).isNotNull();
        assertThat(stock.get("upParticipation").asString()).isEqualTo("1.52000000");
        assertThat(stock.get("downParticipation").asString()).isEqualTo("1.32000000");
        assertThat(stock.get("volatility").asString()).isEqualTo("0.13000000");
        assertThat(stock.get("maxDrawdown").asString()).isEqualTo("-0.48000000");
        // an ETF keeps full precision, and a real-name season never rounds
        assertThat(byTicker(blindAssets, "SPY").get("upParticipation").asString()).isEqualTo("0.98765432");
        assertThat(byTicker(json(pool(real)).get("assets"), "000660").get("upParticipation").asString()).isEqualTo("1.52345678");
    }

    @Test
    void otherMembersSeason404() throws Exception {
        long season = start(true);

        MockHttpServletResponse other = mvc.get().uri("/api/v1/seasons/" + season + "/pool")
                .header("Authorization", "Bearer " + tokens.user(OWNER_ID)).requestAttr(ANONYMOUS, true).exchange().getResponse();
        MockHttpServletResponse missing = pool(season + 1000);

        assertThat(other.getStatus()).isEqualTo(404);
        assertThat(json(other).get("code").asString()).isEqualTo("NOT_FOUND");
        assertThat(other.getContentAsString()).doesNotContain("masked").doesNotContain("가짜");
        assertThat(missing.getStatus()).isEqualTo(404);
        assertThat(mvc.get().uri("/api/v1/seasons/abc/pool").exchange().getResponse().getStatus()).isEqualTo(400);
    }
}

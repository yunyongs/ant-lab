package antlab.api.season;

import static antlab.api.season.SeasonIdRoutes.json;
import static org.assertj.core.api.Assertions.assertThat;

import antlab.support.IntegrationTest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * An unfinished blind season shows no name and no ticker of a masked asset anywhere: not in any season-scoped response (success or
 * error), not in a stored feed body or its template variables. The text is scanned after the season's own labels and the group names
 * are taken out (a label is built from a group name), against every stock of the pool list in the database: a name as a substring, a
 * ticker as a whole token. The walk calls every season-scoped route of the controllers; a route that exists but is neither called
 * here nor on the short allow-list of routes without asset data fails the test, so a new route cannot slip past the scan.
 */
@IntegrationTest
@Sql(scripts = {"/fixtures/cleanup_season_start.sql", "/fixtures/history_pool.sql", "/fixtures/replay_months.sql",
        "/fixtures/turn_returns.sql"})
@Sql(scripts = "/fixtures/cleanup_season_start.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class BlindSeasonLeakScanTest {

    private static final String BLIND = """
            {"riskLimit": "-0.20", "formation": {"goalkeeper": 10, "defender": 30, "midfielder": 30, "forward": 30},
             "nameMode": "BLIND", "pathLength": 12}""";
    private static final String SEASONS = "/api/v1/seasons";

    /** Season-scoped routes that carry numbers only and are not called by the walk. */
    private static final Set<String> NO_ASSET_DATA = Set.of("GET /api/v1/seasons/{seasonId}/score");

    @Autowired
    MockMvcTester mvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    RequestMappingHandlerMapping mappings;

    private final List<String> texts = new ArrayList<>();
    private final Set<String> called = new HashSet<>();

    /** Sends one request, remembers the route it covers and keeps the whole answer (body of a success or an error) for the scan. */
    private MockHttpServletResponse call(String method, String pattern, String uri, String body) throws Exception {
        called.add(method + " " + pattern);
        MockHttpServletResponse r = body == null
                ? mvc.method(org.springframework.http.HttpMethod.valueOf(method)).uri(uri).exchange().getResponse()
                : mvc.method(org.springframework.http.HttpMethod.valueOf(method)).uri(uri).contentType(MediaType.APPLICATION_JSON)
                        .content(body).exchange().getResponse();
        texts.add(method + " " + uri + " -> " + r.getStatus() + " " + r.getContentAsString());
        return r;
    }

    private static String stripped(String text, List<String> allowed) {
        String out = text;
        for (String a : allowed) {
            out = out.replace(a, " ");
        }
        return out;
    }

    private long publicId(long season, String ticker) {
        return jdbc.queryForObject("SELECT l.public_id FROM season_asset_label l JOIN asset a ON a.id = l.asset_id "
                + "WHERE l.season_id = ? AND a.ticker = ?", Long.class, season, ticker);
    }

    @Test
    void noNameAndNoTickerOfAMaskedAssetIsShown() throws Exception {
        MockHttpServletResponse start = call("POST", SEASONS, SEASONS, BLIND);
        assertThat(start.getStatus()).isEqualTo(201);
        long season = json(start).get("id").asLong();
        String base = SEASONS + "/" + season;
        String p = SEASONS + "/{seasonId}";
        SeasonIdRoutes.Played played = SeasonIdRoutes.play(mvc, season, t -> publicId(season, t));
        played.responses().forEach(n -> texts.add(n.toString()));

        call("GET", SEASONS, SEASONS, null);
        call("GET", p, base, null);
        call("GET", p + "/pool", base + "/pool", null);
        call("GET", p + "/prices", base + "/prices?turnNo=1", null);
        call("GET", p + "/holdings", base + "/holdings", null);
        call("GET", p + "/turns", base + "/turns", null);
        call("GET", p + "/turns/{turnNo}", base + "/turns/2", null);
        call("GET", p + "/turns/{turnNo}/ranking", base + "/turns/2/ranking", null);
        call("GET", p + "/turns/{turnNo}/contribution", base + "/turns/2/contribution", null);
        call("GET", p + "/projection", base + "/projection", null);
        long stock = publicId(season, "000660");
        String order = "{\"expectedTurnNo\": 3, \"side\": \"BUY\", \"assetId\": %d, \"quantity\": 1}";
        assertThat(call("POST", p + "/orders/quote", base + "/orders/quote", order.formatted(stock)).getStatus()).isEqualTo(200);
        assertThat(call("POST", p + "/orders", base + "/orders", order.formatted(stock)).getStatus()).isEqualTo(201);
        assertThat(call("POST", p + "/lineup-changes", base + "/lineup-changes", "{\"expectedTurnNo\": 3, \"assetId\": "
                + stock + ", \"declaredPosition\": \"DEFENDER\"}").getStatus()).isEqualTo(200);
        assertThat(call("POST", p + "/formation-changes", base + "/formation-changes", "{\"expectedTurnNo\": 3, \"formation\": "
                + "{\"goalkeeper\": 20, \"defender\": 30, \"midfielder\": 30, \"forward\": 20}, \"reason\": \"scan\"}")
                .getStatus()).isEqualTo(201);

        // representative errors: a real asset id (as a clue would be sent), a turn not played, a route held until the season ends
        long real = jdbc.queryForObject("SELECT id FROM asset WHERE ticker = '000660'", Long.class);
        assertThat(call("POST", p + "/orders", base + "/orders", order.formatted(real)).getStatus()).isEqualTo(422);
        assertThat(call("POST", p + "/orders/quote", base + "/orders/quote", order.formatted(real)).getStatus()).isEqualTo(422);
        assertThat(call("POST", p + "/lineup-changes", base + "/lineup-changes", "{\"expectedTurnNo\": 3, \"assetId\": " + real
                + ", \"declaredPosition\": \"DEFENDER\"}").getStatus()).isEqualTo(422);
        assertThat(call("GET", p + "/turns/{turnNo}", base + "/turns/11", null).getStatus()).isEqualTo(409);
        assertThat(call("GET", p + "/review", base + "/review", null).getStatus()).isEqualTo(409);
        assertThat(call("GET", p + "/report", base + "/report", null).getStatus()).isEqualTo(409);
        assertThat(call("GET", p + "/report/analysis", base + "/report/analysis", null).getStatus()).isEqualTo(409);
        assertThat(call("GET", p, SEASONS + "/" + (season + 100000), null).getStatus()).isEqualTo(404);
        assertThat(call("POST", p + "/turns", base + "/turns", "{\"expectedTurnNo\": 0}").getStatus()).isEqualTo(409);
        // the season still runs: one more turn through the route, then the abandon, which ends the season last
        assertThat(call("POST", p + "/turns", base + "/turns", "{\"expectedTurnNo\": 3}").getStatus()).isEqualTo(201);
        assertThat(call("POST", p + "/abandon", base + "/abandon", "{\"expectedTurnNo\": 4}").getStatus()).isEqualTo(200);
        // the abandoned season is finished now, its review is the reveal: only the routes held until then are asked again here

        // a route of the controllers that the walk does not call (and is not on the allow-list) fails the test
        Set<String> existing = new HashSet<>();
        for (RequestMappingInfo info : mappings.getHandlerMethods().keySet()) {
            for (String pattern : info.getPathPatternsCondition().getPatternValues()) {
                if (pattern.equals(SEASONS) || pattern.startsWith(SEASONS + "/")) {
                    info.getMethodsCondition().getMethods().forEach(m -> existing.add(m.name() + " " + pattern));
                }
            }
        }
        assertThat(existing).as("season routes found in the controllers").hasSizeGreaterThan(15);
        Set<String> uncovered = new HashSet<>(existing);
        uncovered.removeAll(called);
        uncovered.removeAll(NO_ASSET_DATA);
        assertThat(uncovered).as("season routes the leak scan does not call").isEmpty();
        assertThat(existing).as("every called route and every allow-listed route exists").containsAll(called).containsAll(NO_ASSET_DATA);

        // the raw stored feed: bodies and template variables
        List<String> feedRows = jdbc.queryForList("SELECT body || ' ' || template_vars::text FROM turn_feed WHERE season_id = ?",
                String.class, season);
        assertThat(feedRows).as("the walk stored feed rows").isNotEmpty();
        texts.addAll(feedRows);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM turn_feed WHERE season_id = ? AND asset_id IS NOT NULL", Long.class,
                season)).as("some stored sentences name an asset").isPositive();

        List<String> allowed = new ArrayList<>(jdbc.queryForList("SELECT label FROM season_asset_label WHERE season_id = ? "
                + "AND label IS NOT NULL", String.class, season));
        allowed.sort((x, y) -> y.length() - x.length());
        allowed.addAll(jdbc.queryForList("SELECT DISTINCT name FROM asset_group", String.class));
        List<String> names = jdbc.queryForList("SELECT name FROM asset WHERE asset_type = 'STOCK'", String.class);
        List<String> tickers = jdbc.queryForList("SELECT ticker FROM asset WHERE asset_type = 'STOCK'", String.class);
        assertThat(names).isNotEmpty();
        assertThat(texts.size()).as("many answers are scanned").isGreaterThan(60);

        for (String text : texts) {
            String rest = stripped(text, allowed);
            for (String name : names) {
                assertThat(rest).as("name %s", name).doesNotContain(name);
            }
            for (String ticker : tickers) {
                assertThat(Pattern.compile("(?<![A-Za-z0-9.])" + Pattern.quote(ticker) + "(?![A-Za-z0-9.])").matcher(rest).find())
                        .as("ticker %s in %s", ticker, rest.length() > 200 ? rest.substring(0, 200) : rest).isFalse();
            }
        }
    }
}

package antlab.api.season;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Plays a short season on the synthetic pool (000660, 069500, SPY, BRK.B) and returns every response that can carry an asset id,
 * so a test can walk them. {@code idOf} gives the id a client of that season uses for a ticker.
 */
public final class SeasonIdRoutes {

    public record Played(List<String> routes, List<JsonNode> responses, Map<String, Long> ids) {
    }

    private SeasonIdRoutes() {
    }

    public static JsonNode json(MockHttpServletResponse r) throws Exception {
        return JsonMapper.shared().readTree(r.getContentAsString());
    }

    public static MockHttpServletResponse post(MockMvcTester mvc, String uri, String body) {
        return mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(body).exchange().getResponse();
    }

    public static MockHttpServletResponse get(MockMvcTester mvc, String uri) {
        return mvc.get().uri(uri).exchange().getResponse();
    }

    private static JsonNode ok(MockHttpServletResponse r, int status, String route) throws Exception {
        assertThat(r.getStatus()).as(route + " " + r.getContentAsString()).isEqualTo(status);
        return json(r);
    }

    public static Played play(MockMvcTester mvc, long season, Function<String, Long> idOf) throws Exception {
        String base = "/api/v1/seasons/" + season;
        List<String> routes = new ArrayList<>();
        List<JsonNode> out = new ArrayList<>();
        Map<String, Long> ids = new java.util.LinkedHashMap<>();
        for (String t : List.of("000660", "069500", "SPY", "BRK.B")) {
            ids.put(t, idOf.apply(t));
        }
        out.add(ok(get(mvc, base + "/pool"), 200, "pool"));
        routes.add("pool");
        out.add(ok(get(mvc, base + "/prices?turnNo=0"), 200, "prices 0"));
        routes.add("prices 0");

        String[][] team = {{"000660", "10", "FORWARD_BREAKOUT"}, {"069500", "100", "MIDFIELDER"}, {"SPY", "5", "DEFENDER"},
                {"BRK.B", "5", "GOALKEEPER"}};
        for (String[] line : team) {
            String body = "{\"expectedTurnNo\": 0, \"side\": \"BUY\", \"assetId\": " + ids.get(line[0]) + ", \"quantity\": "
                    + line[1] + ", \"declaredPosition\": \"" + line[2] + "\"}";
            out.add(ok(post(mvc, base + "/orders/quote", body), 200, "quote " + line[0]));
            routes.add("quote " + line[0]);
            JsonNode placed = ok(post(mvc, base + "/orders", body), 201, "order " + line[0]);
            assertThat(placed.get("assetId").asLong()).as("order result id").isEqualTo(ids.get(line[0]));
            out.add(placed);
            routes.add("order " + line[0]);
        }
        out.add(ok(get(mvc, base + "/holdings"), 200, "holdings"));
        routes.add("holdings 0");

        for (int turn = 0; turn < 3; turn++) {
            out.add(ok(post(mvc, base + "/turns", "{\"expectedTurnNo\": " + turn + "}"), 201, "advance " + turn));
            routes.add("advance " + turn);
            int now = turn + 1;
            out.add(ok(get(mvc, base + "/turns/" + now), 200, "turn " + now));
            routes.add("turn " + now);
            out.add(ok(get(mvc, base + "/turns/" + now + "/ranking"), 200, "ranking " + now));
            routes.add("ranking " + now);
            out.add(ok(get(mvc, base + "/turns/" + now + "/contribution"), 200, "contribution " + now));
            routes.add("contribution " + now);
            out.add(ok(get(mvc, base + "/prices"), 200, "prices " + now));
            routes.add("prices " + now);
            out.add(ok(get(mvc, base + "/holdings"), 200, "holdings " + now));
            routes.add("holdings " + now);
            if (now == 1) {
                JsonNode changed = ok(post(mvc, base + "/lineup-changes", "{\"expectedTurnNo\": 1, \"assetId\": "
                        + ids.get("069500") + ", \"declaredPosition\": \"DEFENDER\"}"), 200, "lineup change");
                assertThat(changed.get("assetId").asLong()).isEqualTo(ids.get("069500"));
                out.add(changed);
                routes.add("lineup change");
            }
        }
        return new Played(routes, out, ids);
    }

    /** Every non-null {@code assetId} value anywhere in the tree. */
    public static void collectAssetIds(JsonNode node, List<Long> into) {
        if (node.isObject()) {
            node.properties().forEach(e -> {
                if (e.getKey().equals("assetId") && !e.getValue().isNull()) {
                    into.add(e.getValue().asLong());
                } else {
                    collectAssetIds(e.getValue(), into);
                }
            });
        } else if (node.isArray()) {
            node.forEach(n -> collectAssetIds(n, into));
        }
    }

    /**
     * Checks every row of the walk against the database. {@code toReal} maps a shown id to the real asset id (identity in a
     * real-name season), so a swapped pair of ids fails, not only a stray one. Returns the number of feed rows checked.
     */
    public static int verifyRows(Played played, Function<Long, Long> toReal, JdbcTemplate jdbc, long season) {
        int feedRows = 0;
        for (int i = 0; i < played.responses().size(); i++) {
            JsonNode r = played.responses().get(i);
            String route = played.routes().get(i);
            if (route.startsWith("prices")) {
                List<Long> shown = new ArrayList<>();
                for (JsonNode p : r.get("prices")) {
                    long id = p.get("assetId").asLong();
                    shown.add(id);
                    BigDecimal db = jdbc.queryForObject("SELECT price FROM turn_price WHERE season_id = ? AND turn_no = ? AND "
                            + "asset_id = ?", BigDecimal.class, season, r.get("turnNo").asInt(), toReal.apply(id));
                    assertThat(new BigDecimal(p.get("price").asString())).as(route).isEqualByComparingTo(db);
                }
                assertThat(shown).as(route + " order").hasSize(4).isSorted();
            } else if (route.startsWith("holdings")) {
                assertHoldings(r, toReal, jdbc, season, route);
            } else if (route.startsWith("contribution")) {
                assertHoldings(r, toReal, jdbc, season, route);
                JsonNode rows = r.get("holdings");
                for (int k = 1; k < rows.size(); k++) {
                    BigDecimal before = new BigDecimal(rows.get(k - 1).get("contribution").asString());
                    BigDecimal now = new BigDecimal(rows.get(k).get("contribution").asString());
                    assertThat(before.compareTo(now)).as(route + " contribution order").isGreaterThanOrEqualTo(0);
                    if (before.compareTo(now) == 0) {
                        assertThat(rows.get(k - 1).get("assetId").asLong()).as(route + " tie order")
                                .isLessThan(rows.get(k).get("assetId").asLong());
                    }
                }
            } else if (route.startsWith("ranking")) {
                for (String list : List.of("gainers", "losers", "attention", "risingStreaks", "fallingStreaks")) {
                    int rank = 1;
                    for (JsonNode row : r.get(list)) {
                        assertThat(row.get("rank").asInt()).as(route + " " + list).isEqualTo(rank++);
                        assertThat(toReal.apply(row.get("assetId").asLong())).isPositive();
                    }
                }
            }
            feedRows += verifyFeed(r, toReal, jdbc, season);
        }
        return feedRows;
    }

    private static void assertHoldings(JsonNode r, Function<Long, Long> toReal, JdbcTemplate jdbc, long season, String route) {
        List<Long> shown = new ArrayList<>();
        for (JsonNode h : r.get("holdings")) {
            long id = h.get("assetId").asLong();
            shown.add(id);
            Integer quantity = jdbc.queryForObject("SELECT quantity FROM holding WHERE season_id = ? AND asset_id = ?",
                    Integer.class, season, toReal.apply(id));
            assertThat(h.get("quantity").asInt()).as(route + " quantity of " + id).isEqualTo(quantity);
        }
        if (route.startsWith("holdings")) {
            assertThat(shown).as(route + " order").isSorted();
        }
    }

    /** Feed items (turnNo, seq, assetId, body) anywhere in the tree against turn_feed. */
    private static int verifyFeed(JsonNode node, Function<Long, Long> toReal, JdbcTemplate jdbc, long season) {
        int n = 0;
        if (node.isObject()) {
            if (node.has("turnNo") && node.has("seq") && node.has("assetId") && node.has("body")) {
                Long real = jdbc.queryForObject("SELECT asset_id FROM turn_feed WHERE season_id = ? AND turn_no = ? AND seq = ?",
                        Long.class, season, node.get("turnNo").asInt(), node.get("seq").asInt());
                if (node.get("assetId").isNull()) {
                    assertThat(real).isNull();
                } else {
                    assertThat(toReal.apply(node.get("assetId").asLong())).isEqualTo(real);
                    n++;
                }
            }
            for (var e : node.properties()) {
                n += verifyFeed(e.getValue(), toReal, jdbc, season);
            }
        } else if (node.isArray()) {
            for (JsonNode child : node) {
                n += verifyFeed(child, toReal, jdbc, season);
            }
        }
        return n;
    }
}

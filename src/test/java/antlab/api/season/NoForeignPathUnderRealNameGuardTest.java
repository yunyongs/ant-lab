package antlab.api.season;

import static antlab.api.season.SeasonIdRoutes.json;
import static antlab.api.season.SeasonIdRoutes.post;
import static org.assertj.core.api.Assertions.assertThat;

import antlab.support.IntegrationTest;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.JsonNode;

/**
 * PERMANENT GUARD (owner decision, PLAN section 13, 2026-12-04, "Present-day names over historical paths"): a name, a label or a
 * ticker shown anywhere in antlab always labels that asset's own history, or the disclosed proxy series registered for it. No
 * present-day company name is ever shown over another company's path, in any form ("형", "닮은꼴", "요즘의 ..."). Do not delete or
 * weaken this class when it looks unused: it is the test that keeps that decision true, and the decision is not to be reopened
 * without a new owner decision in PLAN section 13.
 *
 * <p>(a) the pairs a season shows (label or name next to indicators and prices) come from one asset id, and the registered proxy
 * series of an asset is the only other source of its returns; (b) the schema has no table that relates two asset identities except
 * the per-season label table, and that table cannot hold another asset's id or a name from outside the pool; (c) no template, notice,
 * main source or web string puts a name slot next to a "형", "닮은꼴" or "요즘의" wording.
 */
@IntegrationTest
@Sql(scripts = {"/fixtures/cleanup_season_start.sql", "/fixtures/history_pool.sql", "/fixtures/replay_months.sql",
        "/fixtures/turn_returns.sql"})
@Sql(scripts = "/fixtures/cleanup_season_start.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class NoForeignPathUnderRealNameGuardTest {

    private static final String BLIND = """
            {"riskLimit": "-0.20", "formation": {"goalkeeper": 10, "defender": 30, "midfielder": 30, "forward": 30},
             "nameMode": "BLIND", "pathLength": 12}""";

    private static final String REAL = """
            {"riskLimit": "-0.20", "formation": {"goalkeeper": 10, "defender": 30, "midfielder": 30, "forward": 30},
             "pathLength": 12}""";

    @Autowired
    MockMvcTester mvc;
    @Autowired
    JdbcTemplate jdbc;

    // ---- (a) the pairs a season shows ---------------------------------------------------------------------------

    @Test
    void everyShownNamePairsWithItsOwnAssetsHistory() throws Exception {
        long season = json(post(mvc, "/api/v1/seasons", BLIND)).get("id").asLong();
        Map<Long, Long> toReal = new HashMap<>();
        jdbc.query("SELECT public_id, asset_id FROM season_asset_label WHERE season_id = ?", rs -> {
            toReal.put(rs.getLong(1), rs.getLong(2));
        }, season);
        SeasonIdRoutes.Played played = SeasonIdRoutes.play(mvc, season, t -> jdbc.queryForObject(
                "SELECT l.public_id FROM season_asset_label l JOIN asset a ON a.id = l.asset_id WHERE l.season_id = ? AND a.ticker = ?",
                Long.class, season, t));

        // the prices and quantities under each shown id are the ones of the real asset behind it
        assertThat(SeasonIdRoutes.verifyRows(played, toReal::get, jdbc, season)).isPositive();

        // the pool: name or label, ticker and indicators of one row all come from one asset
        JsonNode pool = played.responses().get(0);
        int checked = 0;
        for (JsonNode row : pool.get("assets")) {
            long real = toReal.get(row.get("assetId").asLong());
            Map<String, Object> own = jdbc.queryForMap("""
                    SELECT a.market, a.ticker, a.name, a.asset_type, g.name AS group_name, p.system_position, p.up_participation,
                           p.down_participation, p.volatility, p.max_drawdown
                    FROM asset a JOIN asset_group g ON g.id = a.asset_group_id
                    JOIN asset_position p ON p.asset_id = a.id AND p.base_date = DATE '2026-01-02' WHERE a.id = ?""", real);
            assertThat(row.get("market").asString()).isEqualTo(own.get("market"));
            assertThat(row.get("groupName").asString()).isEqualTo(own.get("group_name"));
            assertThat(row.get("systemPosition").asString()).isEqualTo(own.get("system_position"));
            boolean masked = row.get("masked").asBoolean();
            assertThat(masked).isEqualTo("STOCK".equals(own.get("asset_type")));
            if (masked) {
                assertThat(row.get("name").asString()).as("the label is built from this asset's own group").contains((String) own.get("group_name"));
                assertThat(row.get("ticker").isNull()).isTrue();
            } else {
                assertThat(row.get("name").asString()).isEqualTo(own.get("name"));
                assertThat(row.get("ticker").asString()).isEqualTo(own.get("ticker"));
            }
            for (String[] pair : new String[][] {{"upParticipation", "up_participation"}, {"downParticipation", "down_participation"},
                    {"volatility", "volatility"}, {"maxDrawdown", "max_drawdown"}}) {
                BigDecimal exact = (BigDecimal) own.get(pair[1]);
                BigDecimal shown = new BigDecimal(row.get(pair[0]).asString());
                if (masked) {
                    assertThat(shown).isEqualByComparingTo(exact.setScale(2, RoundingMode.HALF_UP));
                } else {
                    assertThat(shown).isEqualByComparingTo(exact);
                }
            }
            checked++;
        }
        assertThat(checked).isEqualTo(4);
    }

    @Test
    void anAssetsOnlyOtherReturnSourceIsItsRegisteredProxySeries() throws IOException {
        List<String[]> assets = csv("db/full/asset.csv");
        List<String[]> proxyMap = csv("db/full/proxy_map.csv");
        Set<String> series = csv("db/full/proxy_series.csv").stream().map(r -> r[0]).collect(Collectors.toSet());
        Set<String> assetKeys = assets.stream().map(r -> r[0] + ":" + r[1]).collect(Collectors.toSet());
        Set<String> mapped = new HashSet<>();
        for (String[] row : proxyMap) {
            mapped.add(row[0] + ":" + row[1]);
            assertThat(assetKeys).as("proxy_map names an asset of the pool: " + row[0] + ":" + row[1]).contains(row[0] + ":" + row[1]);
            assertThat(series).as("series of " + row[1] + " is registered").contains(row[3]);
        }
        for (String[] a : assets) {
            if (a.length > 8 && !a[8].isBlank()) {
                assertThat(mapped).as(a[1] + " shows proxy index '" + a[8] + "', so a proxy row must be registered for it")
                        .contains(a[0] + ":" + a[1]);
            }
        }
        assertThat(assets).hasSizeGreaterThan(100);
    }

    // ---- (b) the schema -------------------------------------------------------------------------------------------

    @Test
    void noTableRelatesTwoAssetIdentitiesExceptTheSeasonLabels() {
        Map<String, Integer> assetRefs = new HashMap<>();
        jdbc.query("""
                SELECT c.conrelid::regclass::text AS t, count(*) AS n FROM pg_constraint c
                WHERE c.contype = 'f' AND c.confrelid = 'asset'::regclass AND c.connamespace = 'public'::regnamespace
                GROUP BY 1""", rs -> {
            assetRefs.put(rs.getString("t"), rs.getInt("n"));
        });
        assertThat(assetRefs).as("tables that refer to asset").isNotEmpty();
        assertThat(assetRefs.entrySet().stream().filter(e -> e.getValue() > 1).map(Map.Entry::getKey).toList())
                .as("a table with two references to asset would relate one asset to another").isEmpty();
        List<String> assetColumns = jdbc.queryForList("""
                SELECT c.table_name || '.' || c.column_name FROM information_schema.columns c
                WHERE c.table_schema = 'public' AND c.column_name LIKE '%asset%' AND c.column_name NOT LIKE '%group%' AND c.table_name <> 'flyway_schema_history'""",
                String.class);
        Map<String, Long> perTable = assetColumns.stream().collect(Collectors.groupingBy(s -> s.substring(0, s.indexOf('.')),
                Collectors.counting()));
        assertThat(perTable.entrySet().stream().filter(e -> e.getValue() > 1).map(Map.Entry::getKey).toList())
                .as("no table holds two asset-valued columns (the season config tables hold none)").isEmpty();
    }

    @Test
    void theSeasonLabelTableCannotHoldAnotherAssetOrAPresentDayName() throws Exception {
        long season = json(post(mvc, "/api/v1/seasons", BLIND)).get("id").asLong();
        List<String> columns = jdbc.queryForList("SELECT column_name FROM information_schema.columns "
                + "WHERE table_schema = 'public' AND table_name = 'season_asset_label' ORDER BY ordinal_position", String.class);
        assertThat(columns).containsExactly("season_id", "asset_id", "public_id", "label", "masked", "created_at");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM pg_constraint WHERE conrelid = 'season_asset_label'::regclass "
                + "AND contype = 'f' AND confrelid = 'asset'::regclass", Long.class)).isEqualTo(1);
        // the label of a row is built from that row's own asset: its group name is inside the label
        int[] checked = {0};
        jdbc.query("""
                SELECT l.label, g.name FROM season_asset_label l JOIN asset a ON a.id = l.asset_id
                JOIN asset_group g ON g.id = a.asset_group_id WHERE l.season_id = ? AND l.label IS NOT NULL""", rs -> {
            assertThat(rs.getString(1)).contains(rs.getString(2));
            checked[0]++;
        }, season);
        assertThat(checked[0]).as("masked rows of this season that were checked").isEqualTo(2);
    }

    // ---- (a) the source of every price -------------------------------------------------------------------------------

    /**
     * Rebuilds every stored price of a season from the returns of the asset that {@code sourceOf} names (the asset itself in a
     * correct season) and reports each price that differs. Independent of the code under test: only {@code asset_month_return},
     * {@code fx_month}, the season path and the turn-0 price are read.
     */
    private List<String> priceViolations(long season, java.util.function.LongUnaryOperator sourceOf) {
        List<String> violations = new ArrayList<>();
        List<Map<String, Object>> blocks = jdbc.queryForList(
                "SELECT turn_no, month_block_id FROM season_path WHERE season_id = ? ORDER BY turn_no", season);
        int current = jdbc.queryForObject("SELECT current_turn_no FROM season WHERE id = ?", Integer.class, season);
        for (Map<String, Object> asset : jdbc.queryForList("""
                SELECT tp.asset_id, tp.price, a.currency FROM turn_price tp JOIN asset a ON a.id = tp.asset_id
                WHERE tp.season_id = ? AND tp.turn_no = 0""", season)) {
            long id = ((Number) asset.get("asset_id")).longValue();
            long source = sourceOf.applyAsLong(id);
            BigDecimal factor = BigDecimal.ONE;
            for (int turn = 1; turn <= current; turn++) {
                long block = ((Number) blocks.get(turn - 1).get("month_block_id")).longValue();
                BigDecimal local = jdbc.queryForObject("SELECT local_return FROM asset_month_return WHERE asset_id = ? AND "
                        + "month_block_id = ?", BigDecimal.class, source, block);
                factor = factor.multiply(BigDecimal.ONE.add(local));
                if ("USD".equals(asset.get("currency"))) {
                    BigDecimal fx = jdbc.queryForObject("SELECT fx_change FROM fx_month WHERE currency = 'USD' AND month_block_id = ?",
                            BigDecimal.class, block);
                    factor = factor.multiply(BigDecimal.ONE.add(fx));
                }
                BigDecimal expected = ((BigDecimal) asset.get("price")).multiply(factor).setScale(0, RoundingMode.HALF_UP);
                BigDecimal stored = jdbc.queryForObject("SELECT price FROM turn_price WHERE season_id = ? AND turn_no = ? AND "
                        + "asset_id = ?", BigDecimal.class, season, turn, id);
                if (expected.compareTo(stored) != 0) {
                    violations.add("asset " + id + " turn " + turn + " stored " + stored + " but the returns of asset " + source
                            + " give " + expected);
                }
            }
        }
        return violations;
    }

    @Test
    void everyStoredPriceIsBuiltFromTheReturnsOfItsOwnAsset() throws Exception {
        long real = json(post(mvc, "/api/v1/seasons", REAL)).get("id").asLong();
        long blind = json(post(mvc, "/api/v1/seasons", BLIND)).get("id").asLong();
        for (long season : new long[] {real, blind}) {
            boolean isBlind = season == blind;
            SeasonIdRoutes.play(mvc, season, t -> isBlind ? jdbc.queryForObject("SELECT l.public_id FROM season_asset_label l JOIN "
                    + "asset a ON a.id = l.asset_id WHERE l.season_id = ? AND a.ticker = ?", Long.class, season, t)
                    : jdbc.queryForObject("SELECT id FROM asset WHERE ticker = ?", Long.class, t));
        }
        // the fixture gives each asset its own return series, so a wrong pairing cannot hide in equal numbers
        long a = jdbc.queryForObject("SELECT id FROM asset WHERE ticker = '000660'", Long.class);
        long b = jdbc.queryForObject("SELECT id FROM asset WHERE ticker = '069500'", Long.class);
        assertThat(jdbc.queryForList("SELECT local_return FROM asset_month_return WHERE asset_id = ? ORDER BY month_block_id", BigDecimal.class, a))
                .isNotEqualTo(jdbc.queryForList("SELECT local_return FROM asset_month_return WHERE asset_id = ? ORDER BY month_block_id",
                        BigDecimal.class, b));

        for (long season : new long[] {real, blind}) {
            assertThat(priceViolations(season, id -> id)).as("season " + season).isEmpty();
            // negative case: the same checker on a deliberately wrong pairing (B's returns under A) must report it
            List<String> wrong = priceViolations(season, id -> id == a ? b : id == b ? a : id);
            assertThat(wrong).as("the guard is not vacuous for season " + season).isNotEmpty()
                    .anyMatch(v -> v.startsWith("asset " + a + " ")).anyMatch(v -> v.startsWith("asset " + b + " "));
        }
        // an asset shows proxy months only when it discloses a proxy index (the registered proxy series, PLAN section 4.7)
        assertThat(jdbc.queryForList("""
                SELECT a.ticker FROM asset a WHERE a.proxy_index_name IS NULL
                AND EXISTS (SELECT 1 FROM asset_month_return r WHERE r.asset_id = a.id AND r.return_kind = 'PROXY_INDEX')""",
                String.class)).as("proxy months without a disclosed proxy").isEmpty();
    }

    // ---- (c) wording -------------------------------------------------------------------------------------------

    /** A name slot followed by 형, or 닮은꼴 / 요즘의 followed by a name slot. */
    private static final Pattern FORBIDDEN = Pattern.compile(
            "(\\{[a-z_]*(name|label|ticker)[a-z_]*\\}|\\$\\{[^}]*(name|label|ticker)[^}]*\\})\\s*(\\(?형\\)?|형 |형$)"
                    + "|(닮은꼴|요즘의)\\s*(\\{[^}]*\\}|\\$\\{[^}]*\\}|\\([^)]*회사[^)]*\\))");

    @Test
    void noTemplateNoticeOrStringPutsANameSlotNextToALookAlikeWording() throws IOException {
        List<Path> files = new ArrayList<>();
        try (Stream<Path> feed = Files.list(Path.of("feed")); Stream<Path> main = Files.walk(Path.of("src/main"));
                Stream<Path> web = Files.exists(Path.of("web/src")) ? Files.walk(Path.of("web/src")) : Stream.empty()) {
            feed.filter(p -> p.toString().endsWith(".csv")).forEach(files::add);
            main.filter(p -> p.toString().endsWith(".java") || p.toString().endsWith(".yml")).forEach(files::add);
            web.filter(p -> p.toString().matches(".*\\.(ts|tsx)$") && !p.toString().matches(".*\\.(test|spec)\\.tsx?$")
                    && !p.toString().contains("/test/") && !p.toString().endsWith("schema.d.ts")).forEach(files::add);
        }
        assertThat(files).as("the scan reads the templates, the main source and the web source").hasSizeGreaterThan(100);
        List<String> hits = new ArrayList<>();
        for (Path file : files) {
            String text = Files.readString(file);
            var m = FORBIDDEN.matcher(text);
            while (m.find()) {
                hits.add(file + ": " + m.group());
            }
        }
        assertThat(hits).as("a present-day name must never label another company's path").isEmpty();
    }

    @Test
    void theWordingPatternCatchesTheForbiddenShapes() {
        assertThat(FORBIDDEN.matcher("{asset_name}형 종목").find()).isTrue();
        assertThat(FORBIDDEN.matcher("${name}형").find()).isTrue();
        assertThat(FORBIDDEN.matcher("닮은꼴 {asset_name}").find()).isTrue();
        assertThat(FORBIDDEN.matcher("요즘의 (회사)").find()).isTrue();
        assertThat(FORBIDDEN.matcher("{asset_name}은(는) {ret}% 올랐다").find()).isFalse();
        assertThat(FORBIDDEN.matcher("성형 수술").find()).isFalse();
    }

    private static List<String[]> csv(String file) throws IOException {
        List<String> lines = Files.readAllLines(Path.of(file));
        List<String[]> out = new ArrayList<>();
        for (String line : lines.subList(1, lines.size())) {
            if (!line.isBlank()) {
                out.add(line.split(",", -1));
            }
        }
        return out;
    }
}

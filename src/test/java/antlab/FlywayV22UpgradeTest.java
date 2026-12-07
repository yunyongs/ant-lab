package antlab;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import antlab.leaderboard.ManagerPartsExclusion;
import antlab.scoring.RatingExclusion;
import antlab.season.NameMode;
import antlab.support.CheckConstraintCatalog;
import antlab.support.FlywayScratchDatabase;
import antlab.support.JpaMappingTest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * V22 (INT-01 PR G) adds the name mode to season, the insert-only season_asset_label table, the asset id ceiling and
 * BLIND in the two exclusion checks, and nothing else. Every named rule is broken once by name. The erd section 18 lists
 * the same names.
 */
@JpaMappingTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class FlywayV22UpgradeTest {

    static final Set<String> EXPECTED = Set.of(
            "season.ck_season_name_mode", "season.ck_season_label_rule", "asset.ck_asset_id_below_public",
            "season_asset_label.pk_season_asset_label", "season_asset_label.fk_season_asset_label_season",
            "season_asset_label.fk_season_asset_label_asset", "season_asset_label.uq_season_asset_label_public_id",
            "season_asset_label.uq_season_asset_label_label", "season_asset_label.ck_season_asset_label_public_id",
            "season_asset_label.ck_season_asset_label_label", "season_asset_label.ck_season_asset_label_masked");

    /** The two checks V22 drops and adds again under the same name. */
    static final Set<String> REPLACED = Set.of("season_score.ck_season_score_rating_exclusion",
            "season_manager_parts.ck_season_manager_parts_exclusion");

    private static final String SEASON = """
            INSERT INTO season (member_id, status, path_length, current_turn_no, seed, engine_version, data_snapshot_date,
                base_date, initial_cash, fee_rate_kr, fee_rate_us, fx_spread_rate, risk_limit,
                start_goalkeeper, start_defender, start_midfielder, start_forward,
                current_goalkeeper, current_defender, current_midfielder, current_forward%s)
            VALUES (?, 'FINISHED', 12, 12, 1, 'test', '2020-01-31', '2020-01-31', 10000000, 0.001, 0.001, 0.004, -0.20,
                10, 30, 40, 20, 10, 30, 40, 20%s) RETURNING id
            """;

    private static final String LABEL = "INSERT INTO season_asset_label (season_id, asset_id, public_id, label, masked) "
            + "VALUES (?, ?, ?, ?, ?)";

    @Autowired
    PostgreSQLContainer postgres;

    private static Set<String> objects(JdbcTemplate j) {
        Set<String> out = new TreeSet<>();
        j.query("""
                SELECT conrelid::regclass::text || '.' || conname FROM pg_constraint
                WHERE connamespace = 'public'::regnamespace AND conrelid::regclass::text <> 'flyway_schema_history'
                UNION
                SELECT tablename || '.' || indexname FROM pg_indexes
                WHERE schemaname = 'public' AND tablename <> 'flyway_schema_history'
                """, rs -> {
            out.add(rs.getString(1));
        });
        return out;
    }

    private static void refused(JdbcTemplate jdbc, String constraint, Consumer<JdbcTemplate> statement) {
        assertThatThrownBy(() -> statement.accept(jdbc)).as(constraint)
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining(constraint);
    }

    private static long season(JdbcTemplate jdbc, long member, String mode, String rule) {
        return jdbc.queryForObject(SEASON.formatted(", name_mode, label_rule_version", ", ?, ?"), Long.class, member, mode, rule);
    }

    private static long asset(JdbcTemplate jdbc, String ticker, String type) {
        return jdbc.queryForObject("""
                INSERT INTO asset (market, ticker, name, asset_type, currency, asset_group_id, listed_on, return_basis)
                VALUES ('KR', ?, ?, ?, 'KRW', (SELECT id FROM asset_group WHERE code = 'T'), DATE '2000-01-04', 'PRICE')
                RETURNING id""", Long.class, ticker, "name " + ticker, type);
    }

    @Test
    void v22AddsExactlyTheNamedConstraintsAndIndexes() {
        try (FlywayScratchDatabase scratch = new FlywayScratchDatabase(postgres, "v22_catalog")) {
            scratch.migrateTo("21");
            Set<String> v21 = objects(new JdbcTemplate(scratch.dataSource()));
            assertThat(scratch.migrateTo("22").migrationsExecuted).isEqualTo(1);
            Set<String> v22 = objects(new JdbcTemplate(scratch.dataSource()));
            Set<String> added = new TreeSet<>(v22);
            added.removeAll(v21);

            assertThat(v21).isSubsetOf(v22);
            assertThat(added).containsExactlyInAnyOrderElementsOf(EXPECTED);
            assertThat(REPLACED).isSubsetOf(v21).isSubsetOf(v22);
            assertThat(EXPECTED).allSatisfy(n -> assertThat(n.substring(n.indexOf('.') + 1).length()).isLessThanOrEqualTo(63));
            assertThat(scratch.migrateTo("22").migrationsExecuted).isZero();
        }
    }

    @Test
    void erdSection18ListsTheSameNamesAndTheReplacedChecks() throws IOException {
        String erd = Files.readString(Path.of("docs/erd.md"), StandardCharsets.UTF_8);
        int start = erd.indexOf("### 18.4 ");
        String section = erd.substring(start, erd.indexOf("### 18.5 ", start));
        Set<String> listed = new TreeSet<>();
        for (String line : section.split("\n")) {
            String[] cells = AuthSchemaCatalogTest.cells(line);
            if (cells != null && cells.length == 4 && cells[0].matches("(ck|pk|fk|uq)_.*")) {
                listed.add(cells[2] + "." + cells[0]);
            }
        }

        Set<String> expected = new TreeSet<>(EXPECTED);
        expected.addAll(REPLACED);
        assertThat(listed).containsExactlyInAnyOrderElementsOf(expected);
    }

    @Test
    void enumConstantsMatchTheCheckListsLetterForLetter() {
        try (FlywayScratchDatabase scratch = new FlywayScratchDatabase(postgres, "v22_enum")) {
            scratch.migrateTo("22");
            Map<String, Set<String>> checks = CheckConstraintCatalog.valueLists(new JdbcTemplate(scratch.dataSource()));

            assertThat(checks.get("season.name_mode")).isEqualTo(names(NameMode.values()));
            assertThat(checks.get("season_score.rating_exclusion")).isEqualTo(names(RatingExclusion.values()));
            assertThat(checks.get("season_manager_parts.exclusion")).isEqualTo(names(ManagerPartsExclusion.values()));
        }
    }

    private static Set<String> names(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).collect(Collectors.toSet());
    }

    @Test
    void everyRuleIsEnforcedByName() {
        try (FlywayScratchDatabase scratch = new FlywayScratchDatabase(postgres, "v22_rules")) {
            scratch.migrateTo("22");
            JdbcTemplate jdbc = new JdbcTemplate(scratch.dataSource());
            jdbc.update("INSERT INTO member (email, name, password) VALUES ('player@example.invalid', 'p1', '!')");
            long member = jdbc.queryForObject("SELECT id FROM member", Long.class);
            jdbc.update("INSERT INTO asset_group (code, name, kind) VALUES ('T', 'test group', 'SECTOR')");

            // season: the mode and its rule version
            long real = jdbc.queryForObject(SEASON.formatted("", ""), Long.class, member);
            assertThat(jdbc.queryForObject("SELECT name_mode FROM season WHERE id = ?", String.class, real)).isEqualTo("REAL");
            long blind = season(jdbc, member, "BLIND", "lbl-v1");
            refused(jdbc, "ck_season_name_mode", j -> season(j, member, "XX", null));
            refused(jdbc, "ck_season_label_rule", j -> season(j, member, "BLIND", null));
            refused(jdbc, "ck_season_label_rule", j -> season(j, member, "REAL", "lbl-v1"));
            refused(jdbc, "ck_season_label_rule", j -> season(j, member, "BLIND", "lbl-v0"));
            refused(jdbc, "ck_season_label_rule", j -> season(j, member, "BLIND", "LBL-v1"));

            // asset ids stay below the season-local range
            long stock = asset(jdbc, "000001", "STOCK");
            long etf = asset(jdbc, "000002", "ETF");
            long other = asset(jdbc, "000003", "STOCK");
            refused(jdbc, "ck_asset_id_below_public", j -> j.update("""
                    INSERT INTO asset (id, market, ticker, name, asset_type, currency, asset_group_id, listed_on, return_basis)
                    OVERRIDING SYSTEM VALUE VALUES (1000000, 'KR', '000009', 'x', 'STOCK', 'KRW',
                        (SELECT id FROM asset_group WHERE code = 'T'), DATE '2000-01-04', 'PRICE')"""));

            // season_asset_label
            jdbc.update(LABEL, blind, stock, 1_000_000, "국내 test group 공격수 A", true);
            jdbc.update(LABEL, blind, etf, 9_999_999, null, false);
            refused(jdbc, "pk_season_asset_label", j -> j.update(LABEL, blind, stock, 1_000_001, "국내 test group 공격수 B", true));
            refused(jdbc, "fk_season_asset_label_season", j -> j.update(LABEL, blind + 1000, other, 1_000_002, "L", true));
            refused(jdbc, "fk_season_asset_label_asset", j -> j.update(LABEL, blind, other + 1000, 1_000_002, "L", true));
            refused(jdbc, "uq_season_asset_label_public_id", j -> j.update(LABEL, blind, other, 1_000_000, "L2", true));
            refused(jdbc, "uq_season_asset_label_label", j -> j.update(LABEL, blind, other, 1_000_003, "국내 test group 공격수 A", true));
            refused(jdbc, "ck_season_asset_label_public_id", j -> j.update(LABEL, blind, other, 999_999, "L3", true));
            refused(jdbc, "ck_season_asset_label_public_id", j -> j.update(LABEL, blind, other, 10_000_000, "L3", true));
            refused(jdbc, "ck_season_asset_label_label", j -> j.update(LABEL, blind, other, 1_000_004, " L4", true));
            refused(jdbc, "ck_season_asset_label_label", j -> j.update(LABEL, blind, other, 1_000_004, "", true));
            refused(jdbc, "ck_season_asset_label_masked", j -> j.update(LABEL, blind, other, 1_000_005, "L5", false));
            refused(jdbc, "ck_season_asset_label_masked", j -> j.update(LABEL, blind, other, 1_000_005, null, true));
            assertThat(jdbc.queryForObject("SELECT count(*) FROM season_asset_label", Long.class)).isEqualTo(2);

            // the two exclusion checks accept BLIND and still refuse a longer word
            String score = """
                    INSERT INTO season_score (season_id, member_id, score_version, score, result_score, process_score, sharpe,
                        bench_sharpe, sharpe_diff, sharpe_diff_percentile, luck_percentile, risk_score, process_items, inputs,
                        rating_exclusion)
                    VALUES (?, ?, 's63-v3', 70, 70, 60, 1, 0.5, 0.5, 0.5, 0.5, 60, 1, '{}', ?)""";
            jdbc.update(score, blind, member, "BLIND");
            refused(jdbc, "ck_season_score_rating_exclusion", j -> j.update(score, real, member, "BLINDX"));
        }
    }

    @Test
    void upgradeKeepsExistingRowsAndGivesSeasonsTheRealMode() {
        try (FlywayScratchDatabase scratch = new FlywayScratchDatabase(postgres, "v22_upgrade")) {
            scratch.migrateTo("21");
            JdbcTemplate jdbc = new JdbcTemplate(scratch.dataSource());
            jdbc.update("INSERT INTO member (email, name, password) VALUES ('player@example.invalid', 'p1', '!')");
            long member = jdbc.queryForObject("SELECT id FROM member", Long.class);
            jdbc.update("INSERT INTO asset_group (code, name, kind) VALUES ('T', 'test group', 'SECTOR')");
            long asset = asset(jdbc, "000001", "STOCK");
            long maxId = asset(jdbc, "000002", "STOCK");
            long first = jdbc.queryForObject(SEASON.formatted("", ""), Long.class, member);
            long second = jdbc.queryForObject(SEASON.formatted("", ""), Long.class, member);
            String score = """
                    INSERT INTO season_score (season_id, member_id, score_version, score, result_score, process_score, sharpe,
                        bench_sharpe, sharpe_diff, sharpe_diff_percentile, luck_percentile, risk_score, process_items, inputs,
                        rating_exclusion)
                    VALUES (?, ?, 's63-v3', 70, 70, 60, 1, 0.5, 0.5, 0.5, 0.5, 60, 1, '{}', ?)""";
            jdbc.update(score, first, member, "NOT_STARTED");
            jdbc.update(score, second, member, null);
            jdbc.update("""
                    INSERT INTO season_manager_parts (season_id, member_id, reference_version, exclusion, part_process,
                        process_score_version, final_multiple) VALUES (?, ?, 'ref69-v1', 'NO_REFERENCE', 60, 's63-v3', 1.08)""",
                    first, member);
            String seasons = "SELECT string_agg(id::text, ',' ORDER BY id) FROM season";
            String before = jdbc.queryForObject(seasons, String.class);

            assertThat(scratch.migrateTo("22").migrationsExecuted).isEqualTo(1);

            assertThat(jdbc.queryForObject(seasons, String.class)).isEqualTo(before);
            assertThat(jdbc.queryForList("SELECT name_mode || ':' || coalesce(label_rule_version, 'null') FROM season", String.class))
                    .containsExactly("REAL:null", "REAL:null");
            assertThat(jdbc.queryForObject("SELECT rating_exclusion FROM season_score WHERE season_id = ?", String.class, first))
                    .isEqualTo("NOT_STARTED");
            assertThat(jdbc.queryForObject("SELECT rating_exclusion FROM season_score WHERE season_id = ?", String.class, second))
                    .isNull();
            assertThat(jdbc.queryForObject("SELECT exclusion FROM season_manager_parts", String.class)).isEqualTo("NO_REFERENCE");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM asset WHERE id IN (?, ?)", Long.class, asset, maxId)).isEqualTo(2);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM season_asset_label", Long.class)).isZero();
        }
    }

    @Test
    void anAssetIdAtTheCeilingMakesV22FailAndRollBack() {
        try (FlywayScratchDatabase scratch = new FlywayScratchDatabase(postgres, "v22_ceiling")) {
            scratch.migrateTo("21");
            JdbcTemplate jdbc = new JdbcTemplate(scratch.dataSource());
            jdbc.update("INSERT INTO asset_group (code, name, kind) VALUES ('T', 'test group', 'SECTOR')");
            jdbc.update("""
                    INSERT INTO asset (id, market, ticker, name, asset_type, currency, asset_group_id, listed_on, return_basis)
                    OVERRIDING SYSTEM VALUE VALUES (1000000, 'KR', '000009', 'x', 'STOCK', 'KRW',
                        (SELECT id FROM asset_group WHERE code = 'T'), DATE '2000-01-04', 'PRICE')""");

            assertThatThrownBy(() -> scratch.migrateTo("22")).isInstanceOf(FlywayException.class);

            assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.tables WHERE table_name = 'season_asset_label'",
                    Long.class)).as("the whole migration rolled back").isZero();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.columns WHERE table_name = 'season' "
                    + "AND column_name IN ('name_mode', 'label_rule_version')", Long.class)).isZero();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM flyway_schema_history WHERE version = '22' AND success",
                    Long.class)).isZero();
            assertThat(jdbc.queryForObject("SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE conname = "
                    + "'ck_season_score_rating_exclusion'", String.class)).doesNotContain("BLIND");

            // the id just below the ceiling is fine
            jdbc.update("DELETE FROM asset");
            jdbc.update("""
                    INSERT INTO asset (id, market, ticker, name, asset_type, currency, asset_group_id, listed_on, return_basis)
                    OVERRIDING SYSTEM VALUE VALUES (999999, 'KR', '000009', 'x', 'STOCK', 'KRW',
                        (SELECT id FROM asset_group WHERE code = 'T'), DATE '2000-01-04', 'PRICE')""");
            assertThat(scratch.migrateTo("22").migrationsExecuted).isEqualTo(1);
        }
    }
}

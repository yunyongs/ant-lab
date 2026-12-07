package antlab.api.season;

import static antlab.api.season.SeasonApiSupport.PROBLEM;
import static antlab.api.season.SeasonApiSupport.VALID_BODY;
import static antlab.api.season.SeasonApiSupport.counts;
import static antlab.api.season.SeasonApiSupport.post;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import antlab.auth.AgentActingAuthentication;
import antlab.common.error.DomainException;
import antlab.common.error.ErrorCode;
import antlab.league.SeasonEntryService;
import antlab.season.FormationDto;
import antlab.season.NameMode;
import antlab.season.SeedGenerator;
import antlab.season.StartSeasonRequest;
import antlab.support.IntegrationTest;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * POST /api/v1/seasons with and without nameMode. Committing mode (no test transaction), so the rollback of a failed
 * label write is real; the rows are deleted after each test. The seed is fixed so a real-name and a blind season walk the
 * same path.
 */
@IntegrationTest
@Sql(scripts = {"/fixtures/cleanup_season_start.sql", "/fixtures/history_pool.sql", "/fixtures/replay_months.sql"})
@Sql(scripts = "/fixtures/cleanup_season_start.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class SeasonStartBlindIntegrationTest {

    @TestConfiguration
    static class FixedSeed {
        @Bean
        @Primary
        SeedGenerator fixedSeed() {
            return () -> 20_261_204L;
        }
    }

    private static final String BLIND_BODY = """
            {"riskLimit": "-0.20", "formation": {"goalkeeper": 10, "defender": 30, "midfielder": 30, "forward": 30},
             "nameMode": "BLIND"}""";

    @Autowired
    MockMvcTester mvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    SeasonEntryService starts;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
        jdbc.update("DELETE FROM member WHERE kind = 'AGENT' AND name = '블라인드 시험 에이전트'");
    }

    private static JsonNode json(MockHttpServletResponse r) throws Exception {
        return JsonMapper.shared().readTree(r.getContentAsString());
    }

    private long start(String body) throws Exception {
        MockHttpServletResponse r = post(mvc, body);
        assertThat(r.getStatus()).as(r.getContentAsString()).isEqualTo(201);
        return json(r).get("id").asLong();
    }

    @Test
    void blindStartWritesOneRowPerPoolAsset() throws Exception {
        MockHttpServletResponse r = post(mvc, BLIND_BODY);
        assertThat(r.getStatus()).as(r.getContentAsString()).isEqualTo(201);
        long id = json(r).get("id").asLong();
        assertThat(json(r).get("nameMode").asString()).isEqualTo("BLIND");

        Map<String, Object> season = jdbc.queryForMap("SELECT name_mode, label_rule_version FROM season WHERE id = ?", id);
        assertThat(season).containsEntry("name_mode", "BLIND").containsEntry("label_rule_version", "lbl-v1");
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT a.ticker, l.public_id, l.label, l.masked FROM season_asset_label l JOIN asset a ON a.id = l.asset_id
                WHERE l.season_id = ? ORDER BY a.ticker""", id);
        assertThat(rows).as("the fixture pool has four assets on the base date").hasSize(4);
        Map<String, Map<String, Object>> byTicker = rows.stream().collect(
                java.util.stream.Collectors.toMap(m -> (String) m.get("ticker"), m -> m));
        assertThat(byTicker.get("000660")).containsEntry("label", "국내 가짜 반도체 공격수 A").containsEntry("masked", true);
        assertThat(byTicker.get("BRK.B")).containsEntry("label", "미국 가짜 반도체 골키퍼 A").containsEntry("masked", true);
        assertThat(byTicker.get("SPY")).containsEntry("label", null).containsEntry("masked", false);
        assertThat(byTicker.get("069500")).containsEntry("label", null).containsEntry("masked", false);
        assertThat(rows).allSatisfy(m -> assertThat((Integer) m.get("public_id")).isBetween(1_000_000, 9_999_999));
        assertThat(rows.stream().map(m -> m.get("public_id")).distinct().count()).isEqualTo(4);
        // the season response names no label and no season-scoped id
        assertThat(r.getContentAsString()).doesNotContain("label").doesNotContain("publicId");
    }

    @Test
    void realStartWritesNoRows() throws Exception {
        MockHttpServletResponse r = post(mvc, VALID_BODY);
        assertThat(r.getStatus()).isEqualTo(201);
        long id = json(r).get("id").asLong();

        assertThat(json(r).get("nameMode").asString()).isEqualTo("REAL");
        assertThat(jdbc.queryForMap("SELECT name_mode, label_rule_version FROM season WHERE id = ?", id))
                .containsEntry("name_mode", "REAL").containsEntry("label_rule_version", null);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM season_asset_label WHERE season_id = ?", Long.class, id)).isZero();
        long explicitReal = start(BLIND_BODY.replace("BLIND", "REAL"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM season_asset_label WHERE season_id = ?", Long.class, explicitReal))
                .isZero();
    }

    @Test
    void pathEqualInBothModes() throws Exception {
        long real = start(VALID_BODY);
        long blind = start(BLIND_BODY);

        String pathSql = "SELECT string_agg(turn_no || ':' || month_block_id, ',' ORDER BY turn_no) FROM season_path WHERE season_id = ?";
        assertThat(jdbc.queryForObject(pathSql, String.class, real)).isNotEmpty()
                .isEqualTo(jdbc.queryForObject(pathSql, String.class, blind));
        String priceSql = "SELECT string_agg(turn_no || ':' || asset_id || ':' || price, ',' ORDER BY turn_no, asset_id) "
                + "FROM turn_price WHERE season_id = ?";
        assertThat(jdbc.queryForObject(priceSql, String.class, real)).isNotEmpty()
                .isEqualTo(jdbc.queryForObject(priceSql, String.class, blind));
        String seedSql = "SELECT seed FROM season WHERE id = ?";
        assertThat(jdbc.queryForObject(seedSql, Long.class, real)).isEqualTo(jdbc.queryForObject(seedSql, Long.class, blind));
    }

    @Test
    void sameSeedGivesTheSameLabelsAndIdsInTwoBlindSeasons() throws Exception {
        long first = start(BLIND_BODY);
        long second = start(BLIND_BODY);

        String sql = "SELECT string_agg(asset_id || ':' || public_id || ':' || coalesce(label, '-'), ',' ORDER BY asset_id) "
                + "FROM season_asset_label WHERE season_id = ?";
        assertThat(jdbc.queryForObject(sql, String.class, first)).isNotEmpty()
                .isEqualTo(jdbc.queryForObject(sql, String.class, second));
    }

    @Test
    void agentMemberBlindRefused422() {
        long agent = jdbc.queryForObject("INSERT INTO member (name, kind) VALUES ('블라인드 시험 에이전트', 'AGENT') RETURNING id",
                Long.class);
        Map<String, Long> before = counts(jdbc);
        SecurityContextHolder.getContext().setAuthentication(new AgentActingAuthentication(agent));

        assertThatThrownBy(() -> starts.start(new StartSeasonRequest(new BigDecimal("-0.20"), new FormationDto(10, 30, 30, 30),
                null, null, NameMode.BLIND)))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.getCode()).isEqualTo(ErrorCode.NAME_MODE_NOT_ALLOWED));
        assertThat(counts(jdbc)).isEqualTo(before);

        starts.start(new StartSeasonRequest(new BigDecimal("-0.20"), new FormationDto(10, 30, 30, 30), null, null, null));
        assertThat(jdbc.queryForObject("SELECT name_mode FROM season WHERE member_id = ?", String.class, agent)).isEqualTo("REAL");
        // the agent's season is cleaned with its rows
        jdbc.update("DELETE FROM turn_price WHERE season_id IN (SELECT id FROM season WHERE member_id = ?)", agent);
        jdbc.update("DELETE FROM season_path WHERE season_id IN (SELECT id FROM season WHERE member_id = ?)", agent);
        jdbc.update("DELETE FROM cash_ledger WHERE season_id IN (SELECT id FROM season WHERE member_id = ?)", agent);
        jdbc.update("DELETE FROM cash_account WHERE season_id IN (SELECT id FROM season WHERE member_id = ?)", agent);
        jdbc.update("DELETE FROM season WHERE member_id = ?", agent);
    }

    @Test
    void leagueEntryBlindRefused422() throws Exception {
        Map<String, Long> before = counts(jdbc);

        MockHttpServletResponse r = post(mvc, BLIND_BODY.replace("\"nameMode\"", "\"leagueId\": 1, \"nameMode\""));

        assertThat(r.getStatus()).isEqualTo(422);
        assertThat(r.getContentType()).startsWith(PROBLEM.toString());
        assertThat(json(r).get("code").asString()).isEqualTo("NAME_MODE_NOT_ALLOWED");
        assertThat(json(r).get("detail").asString()).isEqualTo("블라인드 시즌은 리그와 에이전트에서 아직 쓸 수 없습니다.");
        assertThat(counts(jdbc)).isEqualTo(before);
    }

    @Test
    void unknownNameModeIs400() throws Exception {
        assertThat(post(mvc, BLIND_BODY.replace("BLIND", "SECRET")).getStatus()).isEqualTo(400);
    }

    @Test
    void labelFailureRollsBackWholeStart() throws Exception {
        // 27 stocks of one market, group and position make a bucket with no letter left: the label write fails last
        jdbc.update("""
                INSERT INTO asset (market, ticker, name, asset_type, currency, asset_group_id, listed_on, return_basis)
                SELECT 'KR', 'X' || lpad(n::text, 3, '0'), '가짜 여분 ' || n, 'STOCK', 'KRW',
                       (SELECT id FROM asset_group WHERE code = 'FAKE_SEMI'), DATE '2000-01-04', 'PRICE'
                FROM generate_series(1, 27) n""");
        jdbc.update("""
                INSERT INTO asset_position (asset_id, base_date, base_price, base_fx_rate, window_start, window_end,
                    months_used, up_participation, down_participation, volatility, max_drawdown, system_position)
                SELECT id, DATE '2026-01-02', 100.0000, 1.0000, DATE '2020-01-01', DATE '2025-12-01', 72,
                    1.00000000, 1.00000000, 0.05000000, -0.20000000, 'MIDFIELDER'
                FROM asset WHERE ticker LIKE 'X%' AND name LIKE '가짜 여분%'""");
        Map<String, Long> before = counts(jdbc);
        long labelsBefore = jdbc.queryForObject("SELECT count(*) FROM season_asset_label", Long.class);

        MockHttpServletResponse r = post(mvc, BLIND_BODY);

        assertThat(r.getStatus()).isEqualTo(500);
        assertThat(counts(jdbc)).isEqualTo(before);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM season_asset_label", Long.class)).isEqualTo(labelsBefore);
        // the same pool starts as a real-name season: the failure was the label rule, not the pool
        assertThat(post(mvc, VALID_BODY).getStatus()).isEqualTo(201);
    }
}

package antlab.scoring;

import static antlab.api.season.SeasonIdRoutes.json;
import static antlab.api.season.SeasonIdRoutes.post;
import static org.assertj.core.api.Assertions.assertThat;

import antlab.api.season.SeasonIdRoutes;
import antlab.season.SeedGenerator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The same seed and the same orders in a real-name and a blind season: the ledger, the prices, the turn totals, the reconciliation
 * and the season score are equal, and the stored feed differs only in the rendered text and the name values of its variables.
 */
class BlindRealParityTest extends ScoreApiTestBase {

    @TestConfiguration
    static class FixedSeed {
        @Bean
        @Primary
        SeedGenerator fixedSeed() {
            return () -> 20_261_205L;
        }
    }

    private static final String BODY = """
            {"riskLimit": "-0.20", "formation": {"goalkeeper": 10, "defender": 30, "midfielder": 30, "forward": 30},
             "pathLength": 12%s}""";

    private long start(boolean blind) throws Exception {
        var r = post(mvc, "/api/v1/seasons", BODY.formatted(blind ? ", \"nameMode\": \"BLIND\"" : ""));
        assertThat(r.getStatus()).as(r.getContentAsString()).isEqualTo(201);
        return json(r).get("id").asLong();
    }

    /** Plays the season to its end: the same team, a lineup change and orders at the same turns, through the ids the season shows. */
    private void playToEnd(long season, boolean blind) throws Exception {
        SeasonIdRoutes.play(mvc, season, t -> blind
                ? jdbc.queryForObject("SELECT l.public_id FROM season_asset_label l JOIN asset a ON a.id = l.asset_id "
                        + "WHERE l.season_id = ? AND a.ticker = ?", Long.class, season, t)
                : jdbc.queryForObject("SELECT id FROM asset WHERE ticker = ?", Long.class, t));
        play(season, 3, TURNS);
    }

    private List<Map<String, Object>> rows(String sql, long season) {
        return jdbc.queryForList(sql, season);
    }

    @Test
    void sameSeedSameOrdersGiveTheSameLedgerPricesTotalsAndScores() throws Exception {
        long real = start(false);
        long blind = start(true);
        playToEnd(real, false);
        playToEnd(blind, true);
        assertThat(scoring.ensureMember(memberId()).pendingSeasons()).isZero();

        assertThat(jdbc.queryForObject("SELECT seed FROM season WHERE id = ?", Long.class, real))
                .isEqualTo(jdbc.queryForObject("SELECT seed FROM season WHERE id = ?", Long.class, blind));
        assertThat(rows("SELECT type, amount, balance_after FROM cash_ledger WHERE season_id = ? ORDER BY id", blind))
                .isNotEmpty().isEqualTo(rows("SELECT type, amount, balance_after FROM cash_ledger WHERE season_id = ? ORDER BY id", real));
        assertThat(rows("SELECT turn_no, asset_id, price FROM turn_price WHERE season_id = ? ORDER BY turn_no, asset_id", blind))
                .hasSize(13 * 4).isEqualTo(rows("SELECT turn_no, asset_id, price FROM turn_price WHERE season_id = ? ORDER BY turn_no, asset_id", real));
        String turnSql = "SELECT turn_no, cash_balance, holdings_value, total_value, goalkeeper_value, defender_value, midfielder_value, "
                + "forward_value, drawdown FROM turn WHERE season_id = ? ORDER BY turn_no";
        assertThat(rows(turnSql, blind)).hasSize(TURNS).isEqualTo(rows(turnSql, real));
        String reconSql = "SELECT turn_no, attempt_no, check_code, status, expected_value, actual_value, diff_value, mismatch_count "
                + "FROM reconciliation_log WHERE season_id = ? ORDER BY turn_no, attempt_no, check_code";
        assertThat(rows(reconSql, blind)).isNotEmpty().isEqualTo(rows(reconSql, real));
        assertThat(rows(reconSql, blind)).allSatisfy(r -> assertThat(r.get("status")).isEqualTo("MATCH"));
        String scoreSql = "SELECT score, result_score, process_score, sharpe, bench_sharpe, sharpe_diff, sharpe_diff_percentile, "
                + "luck_percentile, risk_score, discipline_score, diversification_score, turnover_score, consistency_score, "
                + "formation_score, role_score, noise_score, nudge_score, process_items FROM season_score WHERE season_id = ?";
        assertThat(rows(scoreSql, blind)).hasSize(1).isEqualTo(rows(scoreSql, real));
        assertThat(scoreRow(blind).get("rating_exclusion")).isEqualTo("BLIND");
        assertThat(scoreRow(real).get("rating_exclusion")).isNull();
    }

    @Test
    void storedFeedDiffersOnlyInTextAndNameVariables() throws Exception {
        long real = start(false);
        long blind = start(true);
        playToEnd(real, false);
        playToEnd(blind, true);

        String keySql = "SELECT turn_no, seq, kind, template_id, asset_id, asset_group_id, month_event_id, category_hidden, direction, "
                + "strength, repeat_count FROM turn_feed WHERE season_id = ? ORDER BY turn_no, seq";
        assertThat(rows(keySql, blind)).isNotEmpty().isEqualTo(rows(keySql, real));
        List<Map<String, Object>> realFeed = rows("SELECT turn_no, seq, asset_id, body, template_vars::text AS vars FROM turn_feed "
                + "WHERE season_id = ? ORDER BY turn_no, seq", real);
        List<Map<String, Object>> blindFeed = rows("SELECT turn_no, seq, asset_id, body, template_vars::text AS vars FROM turn_feed "
                + "WHERE season_id = ? ORDER BY turn_no, seq", blind);
        int renamed = 0;
        for (int i = 0; i < realFeed.size(); i++) {
            JsonNode r = JsonMapper.shared().readTree((String) realFeed.get(i).get("vars"));
            JsonNode b = JsonMapper.shared().readTree((String) blindFeed.get(i).get("vars"));
            List<String> keysReal = new ArrayList<>(r.propertyNames());
            List<String> keysBlind = new ArrayList<>(b.propertyNames());
            assertThat(keysBlind).as("the same variables").containsExactlyInAnyOrderElementsOf(keysReal);
            for (String key : keysReal) {
                if (!key.equals("asset_name") && !key.equals("focus_name")) {
                    assertThat(b.get(key)).as(key).isEqualTo(r.get(key));
                }
            }
            if (!realFeed.get(i).get("body").equals(blindFeed.get(i).get("body"))) {
                renamed++;
                assertThat(r.has("asset_name") || r.has("focus_name")).as("only a sentence with a name slot differs").isTrue();
            }
        }
        assertThat(renamed).as("some sentences name an asset, so they differ").isPositive();
    }
}

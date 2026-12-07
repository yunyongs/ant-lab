package antlab.api.holding;

import static antlab.api.turn.TurnApiSupport.buy;
import static antlab.api.turn.TurnApiSupport.json;
import static antlab.api.turn.TurnApiSupport.startSeason;
import static antlab.api.turn.TurnViewSupport.getHoldings;
import static org.assertj.core.api.Assertions.assertThat;

import antlab.support.BlindSeasons;
import antlab.support.IntegrationTest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.JsonNode;

/**
 * The balance indicator of the holdings route: weighted participation read from the base-date judgements. In a real-name
 * season the exact values weigh in; in a blind season a masked asset weighs in with its two-decimal value, so the card cannot
 * be used to recover the digits the pool hides. Both modes round the result once to two decimals.
 */
@IntegrationTest
@Sql(scripts = {"/fixtures/cleanup_season_start.sql", "/fixtures/history_pool.sql", "/fixtures/replay_months.sql",
        "/fixtures/turn_returns.sql"})
@Sql(scripts = "/fixtures/cleanup_season_start.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class HoldingsBalanceApiTest {

    @Autowired
    MockMvcTester mvc;
    @Autowired
    JdbcTemplate jdbc;

    private static BigDecimal weighted(BigDecimal value, BigDecimal participation, BigDecimal total) {
        return value.multiply(participation).divide(total, 2, RoundingMode.HALF_UP);
    }

    private void setParticipation(String ticker, String up, String down) {
        jdbc.update("UPDATE asset_position SET up_participation = ?::numeric, down_participation = ?::numeric "
                + "WHERE base_date = DATE '2026-01-02' AND asset_id = (SELECT id FROM asset WHERE ticker = ?)",
                up, down, ticker);
    }

    private JsonNode holdings(long season) throws Exception {
        MockHttpServletResponse r = getHoldings(mvc, season);
        assertThat(r.getStatus()).isEqualTo(200);
        return json(r);
    }

    @Test
    void a_team_with_no_holdings_reads_zero_and_zero() throws Exception {
        long season = startSeason(mvc);
        JsonNode b = holdings(season).get("balance");
        assertThat(b.get("upParticipation").asString()).isEqualTo("0.00000000");
        assertThat(b.get("downParticipation").asString()).isEqualTo("0.00000000");
        assertThat(b.get("stressMarketReturn").asString()).isEqualTo("-0.20000000");
        assertThat(b.get("stressReturn").asString()).isEqualTo("0.00000000");
        assertThat(b.get("unjudgedWeight").asString()).isEqualTo("0.00000000");
    }

    /**
     * The first value from {@code from} upward that weighs differently from its own two-decimal rounding, so the test
     * data proves the rounding of the inputs matters.
     */
    private static BigDecimal exactThatDiffers(String from, BigDecimal value, BigDecimal total) {
        BigDecimal u = new BigDecimal(from);
        for (int i = 0; i < 2000; i++, u = u.add(new BigDecimal("0.0001"))) {
            if (!weighted(value, u, total).equals(weighted(value, u.setScale(2, RoundingMode.HALF_UP), total))) {
                return u.setScale(8);
            }
        }
        throw new IllegalStateException("no exact value differs from " + from);
    }

    @Test
    void a_real_season_weighs_the_exact_participation_and_a_blind_season_the_two_decimal_one() throws Exception {
        long season = startSeason(mvc);
        buy(mvc, jdbc, season, 0, "000660", 150, "FORWARD_BREAKOUT");
        JsonNode first = holdings(season);
        BigDecimal value = new BigDecimal(first.get("holdings").get(0).get("value").asString());
        BigDecimal total = new BigDecimal(first.get("totalValue").asString());
        // the data is chosen so that rounding the inputs first changes the result
        BigDecimal up = exactThatDiffers("1.2000", value, total);
        BigDecimal down = exactThatDiffers("0.5000", value, total);
        setParticipation("000660", up.toPlainString(), down.toPlainString());

        JsonNode real = holdings(season);
        BigDecimal exactUp = weighted(value, up, total);
        BigDecimal exactDown = weighted(value, down, total);
        JsonNode rb = real.get("balance");
        assertThat(rb.get("upParticipation").asString()).isEqualTo(exactUp.setScale(8).toPlainString());
        assertThat(rb.get("downParticipation").asString()).isEqualTo(exactDown.setScale(8).toPlainString());
        BigDecimal exactStress = new BigDecimal("-0.2").multiply(value).multiply(down)
                .divide(total, 2, RoundingMode.HALF_UP);
        assertThat(rb.get("stressReturn").asString()).isEqualTo(exactStress.setScale(8).toPlainString());
        assertThat(rb.get("unjudgedWeight").asString()).isEqualTo("0.00000000");

        BlindSeasons.makeBlind(jdbc, season);
        JsonNode bb = holdings(season).get("balance");
        BigDecimal maskedUp = weighted(value, up.setScale(2, RoundingMode.HALF_UP), total);
        BigDecimal maskedDown = weighted(value, down.setScale(2, RoundingMode.HALF_UP), total);
        assertThat(maskedUp).isNotEqualTo(exactUp);
        assertThat(maskedDown).isNotEqualTo(exactDown);
        assertThat(bb.get("upParticipation").asString()).isEqualTo(maskedUp.setScale(8).toPlainString());
        assertThat(bb.get("downParticipation").asString()).isEqualTo(maskedDown.setScale(8).toPlainString());
        BigDecimal maskedStress = new BigDecimal("-0.2").multiply(value).multiply(down.setScale(2, RoundingMode.HALF_UP))
                .divide(total, 2, RoundingMode.HALF_UP);
        assertThat(bb.get("stressReturn").asString()).isEqualTo(maskedStress.setScale(8).toPlainString());
        // every value of the card has at most two decimals of precision in both modes
        for (JsonNode card : new JsonNode[] {rb, bb}) {
            for (String field : new String[] {"upParticipation", "downParticipation", "stressReturn", "stressMarketReturn"}) {
                BigDecimal v = new BigDecimal(card.get(field).asString());
                assertThat(v.stripTrailingZeros().scale()).as(field).isLessThanOrEqualTo(2);
            }
        }
    }

    @Test
    void an_unmasked_etf_keeps_its_exact_value_in_a_blind_season() throws Exception {
        setParticipation("069500", "0.97654321", "0.88123456");
        long season = startSeason(mvc);
        buy(mvc, jdbc, season, 0, "069500", 800, "MIDFIELDER");
        BlindSeasons.makeBlind(jdbc, season);

        JsonNode h = holdings(season);
        BigDecimal value = new BigDecimal(h.get("holdings").get(0).get("value").asString());
        BigDecimal total = new BigDecimal(h.get("totalValue").asString());
        assertThat(h.get("balance").get("upParticipation").asString())
                .isEqualTo(weighted(value, new BigDecimal("0.97654321"), total).setScale(8).toPlainString());
    }

    @Test
    void a_holding_without_a_base_date_judgement_is_left_out_and_its_weight_is_reported() throws Exception {
        long season = startSeason(mvc);
        buy(mvc, jdbc, season, 0, "000660", 100, "FORWARD_BREAKOUT");
        buy(mvc, jdbc, season, 0, "069500", 100, "MIDFIELDER");
        jdbc.update("UPDATE asset_position SET window_start = NULL, window_end = NULL, months_used = NULL, up_participation = NULL, "
                + "down_participation = NULL, volatility = NULL, max_drawdown = NULL, system_position = NULL "
                + "WHERE base_date = DATE '2026-01-02' AND asset_id = (SELECT id FROM asset WHERE ticker = '000660')");

        JsonNode h = holdings(season);
        BigDecimal total = new BigDecimal(h.get("totalValue").asString());
        BigDecimal forward = null;
        BigDecimal etf = null;
        for (JsonNode item : h.get("holdings")) {
            if ("FORWARD_BREAKOUT".equals(item.get("declaredPosition").asString())) {
                forward = new BigDecimal(item.get("value").asString());
            } else {
                etf = new BigDecimal(item.get("value").asString());
            }
        }
        JsonNode b = h.get("balance");
        assertThat(b.get("unjudgedWeight").asString())
                .isEqualTo(forward.divide(total, 8, RoundingMode.HALF_UP).toPlainString());
        // the unjudged holding leaves the divisor too; cash stays in it
        assertThat(b.get("upParticipation").asString())
                .isEqualTo(weighted(etf, new BigDecimal("1.00000000"), total.subtract(forward)).setScale(8)
                        .toPlainString());
    }

    @Test
    void holdings_that_are_all_unjudged_give_null_participation_and_stress() throws Exception {
        long season = startSeason(mvc);
        buy(mvc, jdbc, season, 0, "000660", 100, "FORWARD_BREAKOUT");
        jdbc.update("UPDATE asset_position SET window_start = NULL, window_end = NULL, months_used = NULL, up_participation = NULL, "
                + "down_participation = NULL, volatility = NULL, max_drawdown = NULL, system_position = NULL "
                + "WHERE base_date = DATE '2026-01-02'");
        JsonNode b = holdings(season).get("balance");
        assertThat(b.get("upParticipation").isNull()).isTrue();
        assertThat(b.get("downParticipation").isNull()).isTrue();
        assertThat(b.get("stressReturn").isNull()).isTrue();
        assertThat(b.get("stressMarketReturn").asString()).isEqualTo("-0.20000000");
        assertThat(new BigDecimal(b.get("unjudgedWeight").asString())).isGreaterThan(BigDecimal.ZERO);
    }
}

package antlab.api.review;

import static org.assertj.core.api.Assertions.assertThat;

import antlab.support.IntegrationTest;
import antlab.support.SqlRecorder;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** The statement count of a review does not depend on the number of turns or feed rows, and nothing writes or locks. */
@IntegrationTest
@Sql(scripts = {"/fixtures/cleanup_season_start.sql", "/fixtures/history_pool.sql", "/fixtures/replay_months.sql",
        "/fixtures/turn_returns.sql"})
@Sql(scripts = "/fixtures/cleanup_season_start.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class SeasonReviewQueryCountTest {

    @Autowired
    MockMvcTester mvc;
    @Autowired
    JdbcTemplate jdbc;

    private List<String> measure(long season) {
        SqlRecorder.start();
        MockHttpServletResponse r = ReviewApiSupport.getReview(mvc, season);
        List<String> sqls = SqlRecorder.stop();
        assertThat(r.getStatus()).isEqualTo(200);
        return sqls;
    }

    private void addChanges(long season, int... turns) {
        for (int turn : turns) {
            jdbc.update("INSERT INTO formation_change (season_id, turn_no, before_goalkeeper, before_defender, "
                    + "before_midfielder, before_forward, after_goalkeeper, after_defender, after_midfielder, after_forward, "
                    + "reason) VALUES (?, ?, 10, 30, 30, 30, 10, 20, 40, 30, '금리 상승')", season, turn);
        }
    }

    @Test
    void 문장_수가_턴_수와_무관하고_쓰기와_잠금이_없다() throws Exception {
        long s12 = ReviewApiSupport.finishedSeason(mvc, jdbc, 12);
        long s24 = ReviewApiSupport.finishedSeason(mvc, jdbc, 24);
        addChanges(s12, 3);
        addChanges(s24, 3, 5, 7);
        long asset = jdbc.queryForObject("SELECT id FROM asset WHERE ticker = '000660'", Long.class);
        for (int seq = 1; seq <= 6; seq++) {
            jdbc.update("INSERT INTO turn_feed (season_id, turn_no, seq, kind, asset_id, template_id, body) "
                    + "VALUES (?, ?, ?, 'RISE', ?, 'TEST_ROW', '문장')", s24, 1 + seq % 3, seq, asset);
        }
        List<String> twelve = measure(s12);
        List<String> twentyFour = measure(s24);
        System.out.println("[M] review Hibernate statements: 12 turns = " + twelve.size() + ", 24 turns = " + twentyFour.size());
        assertThat(twelve).hasSameSizeAs(twentyFour);
        // member, season, league hold, months, events, feed, formation changes
        assertThat(twelve).hasSize(7);
        for (String sql : twelve) {
            String s = sql.toLowerCase(Locale.ROOT);
            assertThat(s).doesNotStartWith("insert").doesNotStartWith("update").doesNotStartWith("delete");
            assertThat(s).doesNotContain("for update").doesNotContain("for share").doesNotContain("for no key update");
        }
    }

    /**
     * A blind review adds a fixed four statements to a real one (the season labels of the name view, the revealed labels with their
     * positions, the path factors, the pool assets), whatever the reveal size.
     */
    @Test
    void blindReviewAddsAFixedNumberOfStatementsWhateverTheRevealSize() throws Exception {
        long real = ReviewApiSupport.finishedSeason(mvc, jdbc, 12);
        long twoRevealed = ReviewApiSupport.blindSeasonWithFixturePath(mvc, jdbc, 12);
        long oneRevealed = ReviewApiSupport.blindSeasonWithFixturePath(mvc, jdbc, 12);
        ReviewApiSupport.finish(jdbc, twoRevealed);
        ReviewApiSupport.finish(jdbc, oneRevealed);
        jdbc.update("""
                UPDATE season_asset_label SET masked = FALSE, label = NULL
                WHERE season_id = ? AND public_id = (SELECT min(public_id) FROM season_asset_label WHERE season_id = ? AND masked)""",
                oneRevealed, oneRevealed);

        int realCount = measure(real).size();
        List<String> two = measure(twoRevealed);
        List<String> one = measure(oneRevealed);

        assertThat(two).hasSameSizeAs(one);
        assertThat(two.size()).as("real %d, blind %d", realCount, two.size()).isEqualTo(realCount + 4);
        assertThat(two.stream().filter(s -> s.toLowerCase(Locale.ROOT).startsWith("select")).count()).isEqualTo(two.size());
    }
}

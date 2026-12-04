package antlab.api.season;

import static antlab.api.season.SeasonIdRoutes.collectAssetIds;
import static antlab.api.season.SeasonIdRoutes.json;
import static antlab.api.season.SeasonIdRoutes.post;
import static org.assertj.core.api.Assertions.assertThat;

import antlab.support.IntegrationTest;
import antlab.support.SqlRecorder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** A real-name season keeps the asset ids and the id order of every response exactly as before, and reads no label row. */
@IntegrationTest
@Sql(scripts = {"/fixtures/cleanup_season_start.sql", "/fixtures/history_pool.sql", "/fixtures/replay_months.sql",
        "/fixtures/turn_returns.sql"})
@Sql(scripts = "/fixtures/cleanup_season_start.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class RealSeasonIdUnchangedTest {

    @Autowired
    MockMvcTester mvc;
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void realSeasonResponsesKeepTheRealIds() throws Exception {
        MockHttpServletResponse start = post(mvc, "/api/v1/seasons",
                "{\"riskLimit\": \"-0.20\", \"formation\": {\"goalkeeper\": 10, \"defender\": 30, \"midfielder\": 30, "
                        + "\"forward\": 30}, \"pathLength\": 12}");
        long season = json(start).get("id").asLong();
        Set<Long> real = new HashSet<>(jdbc.queryForList("SELECT id FROM asset WHERE name LIKE '가짜%'", Long.class));

        SqlRecorder.start();
        SeasonIdRoutes.Played played = SeasonIdRoutes.play(mvc, season,
                t -> jdbc.queryForObject("SELECT id FROM asset WHERE ticker = ?", Long.class, t));
        List<String> sql = SqlRecorder.stop().stream().map(String::toLowerCase).toList();

        List<Long> seen = new ArrayList<>();
        for (int i = 0; i < played.responses().size(); i++) {
            List<Long> ids = new ArrayList<>();
            collectAssetIds(played.responses().get(i), ids);
            assertThat(ids).as("ids of response %d (%s)", i, played.routes().get(i)).isSubsetOf(real);
            if (played.routes().get(i).startsWith("prices")) {
                assertThat(ids).as("prices by asset number").isSorted();
            }
            seen.addAll(ids);
        }
        assertThat(SeasonIdRoutes.verifyRows(played, id -> id, jdbc, season)).as("feed rows compared with turn_feed").isPositive();
        assertThat(new HashSet<>(seen)).isEqualTo(real);
        assertThat(played.ids().values()).containsExactlyInAnyOrderElementsOf(real);
        assertThat(sql).as("the recorder saw the walk").anyMatch(q -> q.contains("turn_price"));
        assertThat(sql).as("a real-name season never reads the label table").noneMatch(q -> q.contains("season_asset_label"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM season_asset_label WHERE season_id = ?", Long.class, season)).isZero();
    }
}

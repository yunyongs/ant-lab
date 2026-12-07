package antlab.api.season;

import static antlab.api.season.SeasonIdRoutes.get;
import static antlab.api.season.SeasonIdRoutes.json;
import static antlab.api.season.SeasonIdRoutes.post;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;

import antlab.season.SeasonProperties;
import antlab.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.JsonNode;

/** The flag antlab.season.blind.enabled gates blind starts only: a running blind season keeps working and is reviewed when it ends. */
@IntegrationTest
@Sql(scripts = {"/fixtures/cleanup_season_start.sql", "/fixtures/history_pool.sql", "/fixtures/replay_months.sql",
        "/fixtures/turn_returns.sql"})
@Sql(scripts = "/fixtures/cleanup_season_start.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class SeasonBlindFlagTurnedOffMidSeasonTest {

    private static final String BODY = """
            {"riskLimit": "-0.20", "formation": {"goalkeeper": 10, "defender": 30, "midfielder": 30, "forward": 30},
             "pathLength": 12, "nameMode": "BLIND"}""";

    @Autowired
    MockMvcTester mvc;
    @Autowired
    JdbcTemplate jdbc;
    @MockitoSpyBean
    SeasonProperties properties;

    @Test
    void aRunningBlindSeasonSurvivesTheFlagBeingTurnedOff() throws Exception {
        MockHttpServletResponse started = post(mvc, "/api/v1/seasons", BODY);
        assertThat(started.getStatus()).as(started.getContentAsString()).isEqualTo(201);
        long season = json(started).get("id").asLong();
        SeasonIdRoutes.play(mvc, season, t -> jdbc.queryForObject("SELECT l.public_id FROM season_asset_label l "
                + "JOIN asset a ON a.id = l.asset_id WHERE l.season_id = ? AND a.ticker = ?", Long.class, season, t));

        doReturn(new SeasonProperties.Blind(false)).when(properties).blind();

        assertThat(post(mvc, "/api/v1/seasons", BODY).getStatus()).as("a new blind start is refused").isEqualTo(422);
        assertThat(get(mvc, "/api/v1/seasons/" + season + "/pool").getStatus()).isEqualTo(200);
        for (int turn = 3; turn < 12; turn++) {
            assertThat(post(mvc, "/api/v1/seasons/" + season + "/turns", "{\"expectedTurnNo\": " + turn + "}").getStatus())
                    .as("turn " + turn).isEqualTo(201);
        }
        MockHttpServletResponse review = get(mvc, "/api/v1/seasons/" + season + "/review");
        assertThat(review.getStatus()).isEqualTo(200);
        JsonNode reveal = json(review).get("assetReveal");
        assertThat(reveal.isArray()).isTrue();
        assertThat(reveal).hasSize(2);
    }
}

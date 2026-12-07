package antlab.scoring;

import static antlab.api.turn.TurnApiSupport.advance;
import static antlab.api.turn.TurnApiSupport.buyTeam;
import static antlab.api.turn.TurnApiSupport.startSeason;
import static org.assertj.core.api.Assertions.assertThat;

import antlab.support.BlindSeasons;
import antlab.support.FakeEngineServer;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.JsonNode;

/**
 * A blind season is scored like any other and left out of the rating: the score row carries {@code BLIND} and has its numbers, no
 * rating row is written, and the member's counts do not move. Precedence: NOT_STARTED, then BLIND, then NO_SCORE.
 */
class SeasonScoreBlindExclusionTest extends ScoreApiTestBase {

    private long blindSeason() throws Exception {
        long season = startedSeason();
        BlindSeasons.makeBlind(jdbc, season);
        play(season, 0, TURNS);
        return season;
    }

    @Test
    void blindSeasonIsScoredButStaysOutOfTheRating() throws Exception {
        long blind = blindSeason();
        long real = finishedSeason();

        scoring.ensureMember(memberId());

        Map<String, Object> row = scoreRow(blind);
        assertThat(row.get("rating_exclusion")).isEqualTo("BLIND");
        assertThat((BigDecimal) row.get("score")).as("the score is computed").isNotNull();
        assertThat(scoreRow(real).get("rating_exclusion")).isNull();
        assertThat(ratedSeasons()).as("no rating row for the blind season").containsExactly(real);
        assertThat(jdbc.queryForObject("SELECT seq_no FROM rating_history WHERE season_id = ?", Integer.class, real)).isEqualTo(1);

        JsonNode dto = body(getScore(blind));
        assertThat(dto.get("ratingExclusion").asString()).isEqualTo("BLIND");
        assertThat(dto.get("countedInRating").asBoolean()).isFalse();
        assertThat(dto.get("score").isNull()).isFalse();
        JsonNode rating = body(getRating());
        assertThat(rating.get("countedSeasons").asInt()).isEqualTo(1);
        assertThat(rating.get("notStartedCount").asInt()).isZero();
        assertThat(rating.get("noScoreCount").asInt()).isZero();
    }

    @Test
    void blindWinsOverNoScore() throws Exception {
        long blind = blindSeason();
        ENGINE.queue(PERCENTILES, 422, "application/problem+json", FakeEngineServer.fixture("problem-path-too-long.json"));

        scoring.ensureMember(memberId());

        Map<String, Object> row = scoreRow(blind);
        assertThat(row.get("score")).as("no distribution, so no score").isNull();
        assertThat(row.get("rating_exclusion")).isEqualTo("BLIND");
        assertThat(ratingRows()).isZero();
    }

    @Test
    void humanNotStartedBlindSeasonStaysNotStarted() throws Exception {
        long season = startSeason(mvc);
        buyTeam(mvc, jdbc, season);
        BlindSeasons.makeBlind(jdbc, season);
        assertThat(advance(mvc, season, 0).getStatus()).isEqualTo(201);
        MockHttpServletResponse r = mvc.post().uri("/api/v1/seasons/" + season + "/abandon").contentType(MediaType.APPLICATION_JSON)
                .content("{\"expectedTurnNo\": 1}").exchange().getResponse();
        assertThat(r.getStatus()).isEqualTo(200);

        scoring.ensureMember(memberId());

        assertThat(scoreRow(season).get("rating_exclusion")).isEqualTo("NOT_STARTED");
        assertThat(ratingRows()).isZero();
    }

    private static SeasonScoreResult result(BigDecimal score) {
        return new SeasonScoreResult("s63-v3", score, null, new BigDecimal("50.00"), null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, 1);
    }

    @Test
    void calculatorPrecedenceIsNotStartedThenBlindThenNoScore() {
        SeasonScoreResult noScore = result(null);
        assertThat(SeasonScoreCalculator.exclusion(true, true, noScore)).isEqualTo(RatingExclusion.NOT_STARTED);
        assertThat(SeasonScoreCalculator.exclusion(false, true, noScore)).isEqualTo(RatingExclusion.BLIND);
        assertThat(SeasonScoreCalculator.exclusion(false, false, noScore)).isEqualTo(RatingExclusion.NO_SCORE);
        assertThat(SeasonScoreCalculator.exclusion(false, false, result(new BigDecimal("50.00")))).isNull();
        assertThat(SeasonScoreCalculator.exclusion(false, true, result(new BigDecimal("50.00"))))
                .isEqualTo(RatingExclusion.BLIND);
    }
}

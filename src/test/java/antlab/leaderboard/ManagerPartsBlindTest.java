package antlab.leaderboard;

import static org.assertj.core.api.Assertions.assertThat;

import antlab.leaderboard.ManagerPartsService.Outcome;
import antlab.leaderboard.ManagerPartsService.Run;
import antlab.support.BlindSeasons;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** A blind season's manager parts are an exclusion row without an engine call; the season does not count anywhere else. */
class ManagerPartsBlindTest extends ManagerPartsTestBase {

    @Test
    void blindSeasonGetsBlindExclusionWithoutAnEngineCall() throws Exception {
        long season = finishedSeason();
        BlindSeasons.makeBlind(jdbc, season);

        Run run = parts.run(1, List.of());

        assertThat(run.attempts()).containsExactly(new ManagerPartsService.Attempt(season, Outcome.EXCLUDED));
        assertThat(partsCalls()).as("no engine call for a blind season").isZero();
        Map<String, Object> row = partsRow(season);
        assertThat(row.get("exclusion")).isEqualTo("BLIND");
        assertThat(row.get("reference_key")).isNull();
        assertThat(row.get("part_return")).isNull();
        assertThat(row.get("final_multiple")).isNotNull();
        assertThat(jdbc.queryForObject("SELECT rating_exclusion FROM season_score WHERE season_id = ?", String.class, season))
                .isEqualTo("BLIND");
    }

    @Test
    void notStartedBeatsBlind() throws Exception {
        long season = notStartedSeason();
        BlindSeasons.makeBlind(jdbc, season);

        parts.run(1, List.of());

        assertThat(partsRow(season).get("exclusion")).isEqualTo("NOT_STARTED");
    }

    @Test
    void theFactoryKnowsBlindWithoutTheEngine() {
        assertThat(ManagerPartsRequestFactory.knownExclusion(antlab.scoring.RatingExclusion.BLIND, 12))
                .isEqualTo(ManagerPartsExclusion.BLIND);
        assertThat(ManagerPartsRequestFactory.knownExclusion(antlab.scoring.RatingExclusion.NOT_STARTED, 12))
                .isEqualTo(ManagerPartsExclusion.NOT_STARTED);
        assertThat(ManagerPartsRequestFactory.knownExclusion(null, 12)).isNull();
    }
}

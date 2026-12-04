package antlab.leaderboard;

import static org.assertj.core.api.Assertions.assertThat;

import antlab.support.TestTokens;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Blind seasons are counted in their own bucket, listed with their reason, and never count toward L or the rank. */
class LeaderboardBlindTest extends LeaderboardTestBase {

    @Autowired
    org.springframework.test.web.servlet.assertj.MockMvcTester mvc;
    @Autowired
    TestTokens tokens;

    @Test
    void blindBucketIsCountedAndNeverRanked() throws Exception {
        long a = human("lb-blind-a");
        counted(a, P.flat("60"));
        counted(a, P.flat("70"));
        counted(a, P.flat("80"));
        excluded(a, "BLIND");
        excluded(a, "BLIND");

        var response = mvc.get().uri("/api/v1/leaderboards/manager").header("Authorization", "Bearer " + tokens.user(a)).exchange()
                .getResponse();
        assertThat(response.getStatus()).isEqualTo(200);
        JsonNode body = JsonMapper.shared().readTree(response.getContentAsString());

        JsonNode row = null;
        for (JsonNode r : body.get("rows")) {
            if (r.get("displayName").asString().equals("lb-blind-a")) {
                row = r;
            }
        }
        assertThat(row).as("three counted seasons make a ranked row").isNotNull();
        assertThat(row.get("counts").get("counted").asInt()).isEqualTo(3);
        assertThat(row.get("counts").get("blind").asInt()).isEqualTo(2);
        assertThat(row.get("seasonsUsed").asInt()).isEqualTo(3);
        JsonNode me = body.get("me");
        assertThat(me.get("counted").asInt()).as("blind seasons are not in the counted number").isEqualTo(3);
        long blindSeasons = 0;
        for (JsonNode s : me.get("seasons")) {
            if (!s.get("excluded").isNull() && s.get("excluded").asString().equals("BLIND")) {
                blindSeasons++;
                assertThat(s.get("used").asBoolean()).isFalse();
                assertThat(s.get("s").isNull()).isTrue();
                assertThat(s.get("parts").isNull()).isTrue();
            }
        }
        assertThat(blindSeasons).isEqualTo(2);
    }
}

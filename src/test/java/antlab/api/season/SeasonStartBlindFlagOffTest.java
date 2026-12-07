package antlab.api.season;

import static antlab.api.season.SeasonApiSupport.PROBLEM;
import static antlab.api.season.SeasonApiSupport.VALID_BODY;
import static antlab.api.season.SeasonApiSupport.counts;
import static antlab.api.season.SeasonApiSupport.post;
import static org.assertj.core.api.Assertions.assertThat;

import antlab.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** With antlab.season.blind.enabled off (the shipped default) a blind start is refused and a real-name start is not affected. */
@IntegrationTest
@Transactional
@TestPropertySource(properties = "antlab.season.blind.enabled=false")
@Sql({"/fixtures/history_pool.sql", "/fixtures/replay_months.sql"})
class SeasonStartBlindFlagOffTest {

    @Autowired
    MockMvcTester mvc;
    @Autowired
    JdbcTemplate jdbc;

    @Test
    void blindStartIsRefused422WhileTheFlagIsOff() throws Exception {
        Map<String, Long> before = counts(jdbc);

        MockHttpServletResponse r = post(mvc, VALID_BODY.replace("}}", "}, \"nameMode\": \"BLIND\"}"));

        assertThat(r.getStatus()).as(r.getContentAsString()).isEqualTo(422);
        assertThat(r.getContentType()).startsWith(PROBLEM.toString());
        var body = JsonMapper.shared().readTree(r.getContentAsString());
        assertThat(body.get("code").asString()).isEqualTo("NAME_MODE_NOT_ALLOWED");
        assertThat(body.get("detail").asString()).isEqualTo("블라인드 시즌은 지금 열려 있지 않습니다.");
        assertThat(counts(jdbc)).isEqualTo(before);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM season_asset_label", Long.class)).isZero();
        assertThat(post(mvc, VALID_BODY).getStatus()).isEqualTo(201);
        assertThat(post(mvc, VALID_BODY.replace("}}", "}, \"nameMode\": \"REAL\"}")).getStatus()).isEqualTo(201);
    }
}

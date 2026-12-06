package antlab.api.quote;

import static org.assertj.core.api.Assertions.assertThat;

import antlab.support.DefaultBearerConfig;
import antlab.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class QuoteApiTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void answers_the_cards_in_file_order_with_a_token() throws Exception {
        MockHttpServletResponse response = mvc.get().uri("/api/v1/quotes").exchange().getResponse();
        assertThat(response.getStatus()).isEqualTo(200);
        JsonNode items = JsonMapper.shared().readTree(response.getContentAsString(java.nio.charset.StandardCharsets.UTF_8)).get("items");
        assertThat(items).hasSize(4);
        assertThat(items.get(0).get("id").asString()).isEqualTo("buffett-rule-1-2");
        assertThat(items.get(0).get("speaker").asString()).isEqualTo("워런 버핏");
        assertThat(items.get(1).get("speaker").asString()).isEqualTo("전 맨체스터 유나이티드 감독 알렉스 퍼거슨");
        assertThat(items.get(2).get("kind").asString()).isEqualTo("ARITHMETIC");
        assertThat(items.get(2).get("speaker").isNull()).isTrue();
        assertThat(items.get(3).get("kind").asString()).isEqualTo("ANECDOTE");
        assertThat(items.get(0).propertyNames()).containsExactlyInAnyOrder("id", "kind", "text", "speaker");
    }

    @Test
    void answers_401_without_a_token() {
        MockHttpServletResponse response = mvc.get().uri("/api/v1/quotes").requestAttr(DefaultBearerConfig.ANONYMOUS, true)
                .exchange().getResponse();
        assertThat(response.getStatus()).isEqualTo(401);
    }
}

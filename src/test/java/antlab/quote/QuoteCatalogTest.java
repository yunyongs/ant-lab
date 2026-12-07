package antlab.quote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class QuoteCatalogTest {

    private static final String HEADER = "id,kind,text_ko,text_en,speaker_ko\n";

    private static List<QuoteDto> real() throws IOException {
        return QuoteCatalog.parse(Files.readString(Path.of("masters/quotes.csv")));
    }

    @Test
    void the_real_file_has_unique_ids_known_kinds_short_texts_and_a_speaker_exactly_for_quotes() throws IOException {
        List<QuoteDto> cards = real();
        assertThat(cards).isNotEmpty();
        assertThat(cards.stream().map(QuoteDto::id)).doesNotHaveDuplicates();
        for (QuoteDto card : cards) {
            assertThat(card.text().length()).isLessThanOrEqualTo(QuoteCatalog.MAX_TEXT_LENGTH);
            assertThat(card.speaker() != null).as(card.id()).isEqualTo(card.kind() == QuoteKind.QUOTE);
        }
        assertThat(new HashSet<>(cards.stream().map(QuoteDto::kind).toList()))
                .containsExactlyInAnyOrder(QuoteKind.QUOTE, QuoteKind.ANECDOTE, QuoteKind.ARITHMETIC);
    }

    @Test
    void the_ferguson_speaker_is_shown_as_the_former_manager_and_the_cards_carry_no_source_or_confidence() throws IOException {
        QuoteDto ferguson = real().stream().filter(c -> c.id().equals("ferguson-attack-defence")).findFirst().orElseThrow();
        assertThat(ferguson.speaker()).isEqualTo("전 맨체스터 유나이티드 감독 알렉스 퍼거슨");
        assertThat(QuoteCatalog.HEADER).doesNotContain("source", "confidence");
        assertThat(QuoteDto.class.getRecordComponents()).extracting("name").containsExactly("id", "kind", "text", "speaker");
    }

    @Test
    void the_classpath_file_loads_in_file_order() {
        assertThat(new QuoteCatalog().list().items()).extracting(QuoteDto::id).first().isEqualTo("buffett-rule-1-2");
    }

    @Test
    void the_image_and_the_build_carry_masters_onto_the_classpath() throws IOException {
        List<String> docker = Files.readAllLines(Path.of("Dockerfile")).stream().map(String::strip).filter(l -> !l.startsWith("#")).toList();
        assertThat(docker.indexOf("COPY masters masters")).isPositive().isLessThan(docker.indexOf("RUN ./gradlew --no-daemon --offline bootJar"));
        assertThat(Files.readAllLines(Path.of(".dockerignore")).stream().map(String::strip)).contains("!masters/");
        assertThat(Files.readString(Path.of("build.gradle"))).contains("from('masters')").contains("into 'masters'");
    }

    @Test
    void a_malformed_file_fails_the_start() {
        assertBad(HEADER + "a,QUOTE,t,t,x\na,QUOTE,t,t,x\n", "repeated");
        assertBad(HEADER + "a,SAYING,t,t,x\n", "unknown kind");
        assertBad(HEADER + "A_1,QUOTE,t,t,x\n", "malformed");
        assertBad(HEADER + "a,QUOTE,t,t,\n", "speaker_ko");
        assertBad(HEADER + "a,ANECDOTE,t,t,x\n", "speaker_ko");
        assertBad(HEADER + "a,ANECDOTE,t,t,\"\"\n", "speaker_ko");
        assertBad(HEADER + "a,ANECDOTE,t,t,   \n", "speaker_ko");
        assertBad(HEADER + "a,QUOTE,t,t,\"\"\n", "speaker_ko");
        assertBad(HEADER + "a,ANECDOTE,\"" + "가".repeat(QuoteCatalog.MAX_TEXT_LENGTH + 1) + "\",t,\n", "longer than");
        assertBad(HEADER + "a,ANECDOTE,t,,\n", "text_en");
        assertBad(HEADER, "no card");
        assertBad("id,kind,text_ko,text_en,source\na,QUOTE,t,t,x\n", "header");
        assertBad(HEADER + "a,QUOTE,t,t\n", "cells");
    }

    @Test
    void a_missing_resource_and_bad_utf8_fail_loading() {
        ClassLoader missing = new ClassLoader(null) {
        };
        assertThatThrownBy(() -> QuoteCatalog.readClasspath(missing)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not on the classpath");
        ClassLoader badUtf8 = new ClassLoader(null) {
            @Override
            public java.io.InputStream getResourceAsStream(String name) {
                return new java.io.ByteArrayInputStream(new byte[] {'i', 'd', (byte) 0xC3, (byte) 0x28});
            }
        };
        assertThatThrownBy(() -> QuoteCatalog.readClasspath(badUtf8)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("UTF-8");
    }

    private static void assertBad(String csv, String message) {
        assertThatThrownBy(() -> new QuoteCatalog(csv)).isInstanceOf(IllegalStateException.class).hasMessageContaining(message);
    }
}

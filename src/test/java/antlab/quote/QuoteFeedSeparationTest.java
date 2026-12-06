package antlab.quote;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A speaker is a proper noun and the turn feed carries none, so no feed file may hold a card text or a speaker name. */
class QuoteFeedSeparationTest {

    private static final List<String> FEED_FILES = List.of("feed/templates.csv", "feed/notices.csv", "feed/variables.csv");

    @Test
    void no_feed_file_contains_a_quote_text_or_a_speaker_name() throws IOException {
        List<QuoteDto> cards = QuoteCatalog.parse(Files.readString(Path.of("masters/quotes.csv")));
        List<String> needles = new ArrayList<>();
        for (QuoteDto card : cards) {
            needles.add(card.text());
            if (card.speaker() != null) {
                needles.add(card.speaker());
                // the bare name too: the last words of "전 맨체스터 유나이티드 감독 알렉스 퍼거슨" are the person
                String[] words = card.speaker().split(" ");
                needles.add(words[words.length - 1]);
            }
        }
        needles.add("버핏");
        for (String file : FEED_FILES) {
            String content = Files.readString(Path.of(file));
            for (String needle : needles) {
                assertThat(content).as(file + " must not contain " + needle).doesNotContain(needle);
            }
        }
    }
}

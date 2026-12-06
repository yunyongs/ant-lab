package antlab.quote;

import antlab.feed.FeedCsvReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Cards of {@code masters/quotes.csv}, read once at start. A malformed file fails the start, as the feed templates do. */
@Component
public class QuoteCatalog {

    static final String RESOURCE = "masters/quotes.csv";
    static final List<String> HEADER = List.of("id", "kind", "text_ko", "text_en", "speaker_ko");
    static final int MAX_TEXT_LENGTH = 200;
    private static final Pattern ID = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

    private final List<QuoteDto> cards;

    public QuoteCatalog() {
        this(readClasspath(QuoteCatalog.class.getClassLoader()));
    }

    QuoteCatalog(String csv) {
        this.cards = List.copyOf(parse(csv));
    }

    public QuoteListDto list() {
        return new QuoteListDto(cards);
    }

    static List<QuoteDto> parse(String csv) {
        List<QuoteDto> out = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        int line = 1;
        for (List<String> row : FeedCsvReader.read(csv, HEADER)) {
            line++;
            String id = row.get(0);
            String where = "quotes.csv record " + line + ": ";
            if (id == null || !ID.matcher(id).matches() || !ids.add(id)) {
                throw new IllegalStateException(where + "id is missing, malformed or repeated");
            }
            QuoteKind kind;
            try {
                kind = QuoteKind.valueOf(String.valueOf(row.get(1)));
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException(where + "unknown kind " + row.get(1));
            }
            String text = row.get(2);
            if (text == null || text.isBlank() || text.length() > MAX_TEXT_LENGTH) {
                throw new IllegalStateException(where + "text_ko is empty or longer than " + MAX_TEXT_LENGTH + " characters");
            }
            if (row.get(3) == null || row.get(3).isBlank()) {
                throw new IllegalStateException(where + "text_en is empty");
            }
            String speaker = row.get(4);
            // An unquoted empty cell is null; a quoted empty or whitespace-only cell is not a speaker and not null either.
            boolean valid = kind == QuoteKind.QUOTE ? speaker != null && !speaker.isBlank() : speaker == null;
            if (!valid) {
                throw new IllegalStateException(where + "speaker_ko must be present exactly for QUOTE and empty (unquoted) otherwise");
            }
            out.add(new QuoteDto(id, kind, text, speaker));
        }
        if (out.isEmpty()) {
            throw new IllegalStateException("quotes.csv has no card");
        }
        return out;
    }

    static String readClasspath(ClassLoader loader) {
        try (InputStream in = loader.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException(RESOURCE + " is not on the classpath");
            }
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(in.readAllBytes())).toString();
        } catch (CharacterCodingException e) {
            throw new IllegalStateException(RESOURCE + " is not valid UTF-8", e);
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + RESOURCE, e);
        }
    }
}

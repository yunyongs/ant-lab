package antlab;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** 실습 DDL의 [스키마] 구간과 Flyway 리소스가 글자 단위로 같은지 검사한다. */
class SchemaParityTest {

    private static final List<SchemaFile> FILES = List.of(
            new SchemaFile(Path.of("db/01_schema_history.sql"),
                    Path.of("src/main/resources/db/migration/V1__schema_history.sql")),
            new SchemaFile(Path.of("db/02_schema_season.sql"),
                    Path.of("src/main/resources/db/migration/V2__schema_season.sql")),
            new SchemaFile(Path.of("db/03_schema_account.sql"),
                    Path.of("src/main/resources/db/migration/V3__schema_account.sql")));

    @Test
    void 세_마이그레이션은_원본_스키마_구간과_같다() throws IOException {
        for (SchemaFile file : FILES) {
            String expected = schemaSection(Files.readString(file.source(), StandardCharsets.UTF_8));
            String actual = Files.readString(file.migration(), StandardCharsets.UTF_8);
            assertThat(actual.equals(expected)).as(
                    "%s (최초 차이 위치=%d, 기대 길이=%d, 실제 길이=%d)",
                    file.migration(), firstDifference(expected, actual), expected.length(), actual.length())
                    .isTrue();
        }
    }

    /** An applied version is never edited; change it with a new file. V4 onward has no db/ counterpart. */
    private static final Map<String, String> PINNED_SHA256 = Map.ofEntries(
            Map.entry("V1__schema_history.sql", "b0cb1398ec6d7ab1d3e387fbb3359eafc5d6faefd71db3a0f30b55261566d9cf"),
            Map.entry("V2__schema_season.sql", "b7ccc19afbcd81525711a424454d64895c6f6a41c0669aa9d44e9f780874ef8d"),
            Map.entry("V3__schema_account.sql", "3fe8c700cd613bc0b3f5eba6e4a9524e8a9839da48da64cc580f851d5b55aa05"),
            Map.entry("V4__auth.sql", "3b1552c91557615f39cb4037fc4b19995fd79ac03fe4b8d63155a72bc43ec1f8"),
            Map.entry("V5__collected_data.sql", "ecb49d1eb1daa4bd8614b31b00bd7f8521ea09e9465c42a0d4e7a6abf2b321ed"),
            Map.entry("V6__agent.sql", "e4b6102f5ff7f048bd4c96e88f70f8266dad60b5e9ed0d00df4574fe47e75c34"),
            Map.entry("V7__season_halted.sql", "2d3830b78cd533eee550ac6622957df8f32173a0464b7addafa5bea422fda1a4"),
            Map.entry("V8__season_score_rating.sql", "a347e79b3c5c2de868da0267d6c514ec61ac56f5a63a630a6ab258dc506a2bda"),
            Map.entry("V9__projection.sql", "b38d7c9bc8ac75c97fa059bffc19c08a50be9dd24ba6832bcde10e5c6f9b115f"),
            Map.entry("V10__projection_start_turn.sql", "06f351f7ccc286ddfa6bed32fc2d81d397f6f1eba6aafefac0953236a434bf63"),
            Map.entry("V11__month_block_regime_label.sql", "993e15bd9f257e4940985657946452a468d6bd1777b5c7e0b8d1d6ae3d90405c"),
            Map.entry("V12__macro_series.sql", "e83778f74a85ce8df07a7e093790c55208f7c07523a0acc2a5a0093d481b5eb5"),
            Map.entry("V13__obs_views.sql", "199e3a862632effe5ba17128557a322270bac226dbcd5e948009f168692d0b42"),
            Map.entry("V14__season_pause_void.sql", "0e6ca30cd1ef65b611539935526d55bcdf3959fad15093c9318d039b518ee01a"),
            Map.entry("V15__persona_version.sql", "7d8ccfe6bf5aeac33fc7e287e02f6ae04486e4a01aac0ecb6492512498cc20d9"),
            Map.entry("V16__league.sql", "855730fe48b0a9b969763bb5fb5f43a9161bea42540a5f361cc9114803eb6b0b"),
            Map.entry("V17__drop_asset_proxy_etf.sql", "fae1cba6d49e5438e3c7a72cd08b98d920284eda8deeda24954cd9c09923223e"),
            Map.entry("V18__agent_memory.sql", "1040ae3b6f5ef85e5565af5d4049da5948043244277cfbc7ea42a8d67126c2db"),
            Map.entry("V19__agent_memory_followup.sql", "96d8bbb5dd257bddcb7646d237af1bc262cb35bde2d964d0fa1995751558d1aa"),
            Map.entry("V20__detection.sql", "6f5f4d8e2d829144fbdf298f0fb662374370f70991a0626a6238ba7bec5a7715"),
            Map.entry("V21__manager_score.sql", "e355766d1fa57d47fe7ef27cab2e3a758e6911ecf19107a0f47ce18b0512abf9"),
            Map.entry("V22__blind_season.sql", "2d03f12d1fcc91517e308b43f8bf4d96116fe6858ad631bf4f62b37833ccb7e1"));

    private static final Path MIGRATION_DIR = Path.of("src/main/resources/db/migration");

    @Test
    void 모든_마이그레이션_내용이_고정되어_있다() throws Exception {
        for (Map.Entry<String, String> pin : PINNED_SHA256.entrySet()) {
            byte[] bytes = Files.readAllBytes(MIGRATION_DIR.resolve(pin.getKey()));
            String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            assertThat(actual.equals(pin.getValue()))
                    .as("%s: 적용된 버전은 고치지 않는다 — 변경은 다음 번호의 새 파일로 한다", pin.getKey())
                    .isTrue();
        }
    }

    @Test
    void 마이그레이션_파일마다_고정값이_있다() throws IOException {
        try (var files = Files.list(MIGRATION_DIR)) {
            assertThat(files.map(f -> f.getFileName().toString()).toList())
                    .as("고정값 없는 마이그레이션이 있으면 안 된다 — 새 파일은 PINNED_SHA256 에 함께 넣는다")
                    .containsExactlyInAnyOrderElementsOf(PINNED_SHA256.keySet());
        }
    }

    @Test
    void 표식은_시작과_종료가_각각_하나여야_한다() {
        assertThatThrownBy(() -> schemaSection("-- [스키마]\nCREATE TABLE x (id int);\n"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> schemaSection("-- [스키마]\n-- [/스키마]\n-- [/스키마]\n"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> schemaSection("-- [/스키마]\n-- [스키마]\n"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 공백_주석_개행_한_글자_차이는_검출된다() {
        String source = "-- [스키마] 설명\n-- 원본 주석\nCREATE TABLE x (id int);\n-- [/스키마]\n";
        assertThat(schemaSection(source)).isEqualTo("-- 원본 주석\nCREATE TABLE x (id int);\n");
        String section = schemaSection(source);
        assertThat(firstDifference(section, section + "\n")).isEqualTo(section.length());
        assertThat(firstDifference(section, "-- 원본 주석 변경\nCREATE TABLE x (id int);\n")).isEqualTo(8);
        assertThat(firstDifference(section, section)).isEqualTo(-1);

        String crlfSource = source.replace("\n", "\r\n");
        assertThat(schemaSection(crlfSource)).isNotEqualTo(schemaSection(source));
    }

    static String schemaSection(String source) {
        List<Integer> starts = markerLineStarts(source, START_MARKER);
        List<Integer> ends = markerLineStarts(source, END_MARKER);

        if (starts.size() != 1 || ends.size() != 1 || starts.get(0) >= ends.get(0)) {
            throw new IllegalArgumentException("[스키마] 표식이 정확히 하나의 올바른 구간이어야 합니다.");
        }

        int contentStart = lineEnd(source, starts.get(0));
        if (contentStart > ends.get(0)) {
            throw new IllegalArgumentException("[스키마] 표식이 정확히 하나의 올바른 구간이어야 합니다.");
        }
        return source.substring(contentStart, ends.get(0));
    }

    private static final String START_MARKER = "-- [스키마]";
    private static final String END_MARKER = "-- [/스키마]";
    private static final Pattern START_LINE = Pattern.compile(
            "(?m)^-- \\[스키마\\][^\\r\\n]*(?:\\r\\n|\\r|\\n|$)");
    private static final Pattern END_LINE = Pattern.compile(
            "(?m)^-- \\[\\/스키마\\][^\\r\\n]*(?:\\r\\n|\\r|\\n|$)");

    private static List<Integer> markerLineStarts(String source, String marker) {
        Pattern pattern = START_MARKER.equals(marker) ? START_LINE : END_LINE;
        Matcher matcher = pattern.matcher(source);
        List<Integer> positions = new java.util.ArrayList<>();
        while (matcher.find()) {
            positions.add(matcher.start());
        }
        return List.copyOf(positions);
    }

    private static int lineEnd(String source, int lineStart) {
        int lf = source.indexOf('\n', lineStart);
        int cr = source.indexOf('\r', lineStart);
        int newline;
        if (lf < 0) {
            newline = cr;
        } else if (cr < 0) {
            newline = lf;
        } else {
            newline = Math.min(lf, cr);
        }
        if (newline < 0) {
            return source.length();
        }
        if (source.charAt(newline) == '\r' && newline + 1 < source.length()
                && source.charAt(newline + 1) == '\n') {
            return newline + 2;
        }
        return newline + 1;
    }

    private static int firstDifference(String expected, String actual) {
        int commonLength = Math.min(expected.length(), actual.length());
        for (int i = 0; i < commonLength; i++) {
            if (expected.charAt(i) != actual.charAt(i)) {
                return i;
            }
        }
        return expected.length() == actual.length() ? -1 : commonLength;
    }

    private record SchemaFile(Path source, Path migration) {
    }
}

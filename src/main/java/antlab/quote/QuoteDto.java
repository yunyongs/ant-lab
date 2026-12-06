package antlab.quote;

import antlab.common.exposure.ExposedFrom;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;

/** One card of {@code masters/quotes.csv}. Not read from a table; it is static text for the review page. */
public record QuoteDto(
        @ExposedFrom({})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Card id, unique in the file / 카드 번호, 파일 안에서 유일")
        String id,
        @ExposedFrom({})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "QUOTE is a saying, ANECDOTE a story that is not evidence, ARITHMETIC a plain calculation / "
                + "QUOTE 는 명언, ANECDOTE 는 증거가 아닌 일화, ARITHMETIC 은 단순 산수")
        QuoteKind kind,
        @ExposedFrom({})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Korean text of the card / 카드의 한국어 문장")
        String text,
        @ExposedFrom({})
        @Schema(requiredMode = RequiredMode.NOT_REQUIRED, nullable = true,
                description = "Speaker with title; null unless the kind is QUOTE / 직함을 포함한 말한 사람, QUOTE 가 아니면 null")
        String speaker) {
}

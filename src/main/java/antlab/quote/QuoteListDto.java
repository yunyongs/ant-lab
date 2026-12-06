package antlab.quote;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.util.List;

/** Cards in file order. An object, not a bare array, so a field can be added later. */
public record QuoteListDto(
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Cards in file order / 파일 순서의 카드")
        List<QuoteDto> items) {
}

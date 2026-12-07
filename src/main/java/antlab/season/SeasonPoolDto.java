package antlab.season;

import antlab.common.exposure.ExposedFrom;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.util.List;

/**
 * The pool of one season on its base date, as that season shows it. The components of {@code assets} are checked in
 * their own record ({@link SeasonPoolAssetDto}), as for the season-less pool.
 */
public record SeasonPoolDto(
        @ExposedFrom("season.name_mode")
        @Schema(requiredMode = RequiredMode.REQUIRED)
        NameMode nameMode,
        @Schema(requiredMode = RequiredMode.REQUIRED)
        List<SeasonPoolAssetDto> assets) {
}

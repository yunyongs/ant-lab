package antlab.season;

import antlab.asset.Market;
import antlab.common.exposure.ExposedFrom;
import antlab.season.label.RevealedAssetLabelRow;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;

/** What a masked asset of a finished blind season really was. Only the review of a finished season carries it. */
@Schema(description = "A masked asset of a finished blind season: its label and what it really was / 끝난 블라인드 시즌에서 가렸던 "
        + "종목: 이름표와 실제 모습")
public record AssetRevealDto(
        @ExposedFrom("season_asset_label.public_id")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "The season-scoped asset id the season showed / 시즌이 보인 "
                + "시즌 범위 종목 번호")
        Long assetId,
        @ExposedFrom("season_asset_label.label")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "The label the asset wore / 종목이 달았던 이름표")
        String label,
        @ExposedFrom("asset.market")
        @Schema(requiredMode = RequiredMode.REQUIRED)
        Market market,
        @ExposedFrom("asset.ticker")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "The real ticker / 실제 종목 코드")
        String ticker,
        @ExposedFrom("asset.name")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "The real name / 실제 종목 이름")
        String name) {

    static AssetRevealDto from(RevealedAssetLabelRow row) {
        return new AssetRevealDto((long) row.publicId(), row.label(), row.market(), row.ticker(), row.name());
    }
}

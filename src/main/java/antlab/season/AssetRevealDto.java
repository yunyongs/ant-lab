package antlab.season;

import antlab.asset.Market;
import antlab.asset.Position;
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
        String name,
        @ExposedFrom("asset_position.system_position")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "The position the label was built from: the base-date judgement over the "
                + "three years before the start / 이름표가 만들어진 포지션: 시작일 기준 지난 3년의 판정")
        Position labelPosition,
        @ExposedFrom({"asset_month_return.local_return", "fx_month.fx_change"})
        @Schema(requiredMode = RequiredMode.REQUIRED, nullable = true, description = "The position measured again on the months of this "
                + "season; null when the season has too few up or down months to measure / 이 시즌의 달로 다시 잰 포지션, 오른 달이나 빠진 달이 부족해 잴 수 없으면 null")
        Position seasonPosition) {

    static AssetRevealDto from(RevealedAssetLabelRow row, Position seasonPosition) {
        return new AssetRevealDto((long) row.publicId(), row.label(), row.market(), row.ticker(), row.name(),
                row.systemPosition(), seasonPosition);
    }
}

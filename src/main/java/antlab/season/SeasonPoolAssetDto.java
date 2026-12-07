package antlab.season;

import antlab.asset.AssetGroupKind;
import antlab.asset.AssetType;
import antlab.asset.Market;
import antlab.asset.Position;
import antlab.asset.PoolAssetDto;
import antlab.asset.ReturnBasis;
import antlab.common.exposure.ExposedFrom;
import antlab.common.money.MoneyMath;
import antlab.season.label.SeasonNameView;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.math.BigDecimal;

/**
 * One asset of the season-scoped pool. The shape of {@link PoolAssetDto} plus {@code masked}: in a blind season a
 * masked stock carries its label as the name, no ticker, a season-scoped id and indicators rounded to two decimal
 * places (still sent as scale-8 strings). Everything else is the real pool row.
 */
public record SeasonPoolAssetDto(
        @ExposedFrom({"asset.id", "season_asset_label.public_id"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Season-scoped asset id: in a REAL season the pool "
                + "asset id, in a BLIND season a per-season id (1,000,000 or more) that only this list resolves. Not "
                + "shown to the player / 시즌 범위 종목 번호: 실명 시즌은 풀 종목 번호, 블라인드 시즌은 시즌마다 다른 "
                + "번호(1,000,000 이상)이며 이 목록만 풀어 준다. 표시하지 않는다")
        Long assetId,
        @ExposedFrom("asset.market")
        @Schema(requiredMode = RequiredMode.REQUIRED)
        Market market,
        @ExposedFrom("asset.ticker")
        @Schema(requiredMode = RequiredMode.REQUIRED, types = {"string", "null"},
                description = "Null for a masked asset / 가린 종목이면 null")
        String ticker,
        @ExposedFrom({"asset.name", "season_asset_label.label"})
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "The label for a masked asset, otherwise the asset "
                + "name / 가린 종목은 이름표, 아니면 종목 이름")
        String name,
        @ExposedFrom("asset.asset_type")
        @Schema(requiredMode = RequiredMode.REQUIRED)
        AssetType assetType,
        @ExposedFrom("asset.return_basis")
        @Schema(requiredMode = RequiredMode.REQUIRED)
        ReturnBasis returnBasis,
        @ExposedFrom("asset.proxy_index_name")
        @Schema(requiredMode = RequiredMode.REQUIRED, types = {"string", "null"},
                description = "Generic name of the index that fills the months without an actual return, for any asset "
                        + "that has proxy months (ETF or stock) / 실제 수익률이 없는 달을 채우는 대체 지수의 일반 이름"
                        + "(대체 달이 있는 ETF·개별 주식)")
        String proxyIndexName,
        @ExposedFrom("asset.asset_group_id")
        @Schema(requiredMode = RequiredMode.REQUIRED)
        Long groupId,
        @ExposedFrom("asset_group.name")
        @Schema(requiredMode = RequiredMode.REQUIRED)
        String groupName,
        @ExposedFrom("asset_group.kind")
        @Schema(requiredMode = RequiredMode.REQUIRED)
        AssetGroupKind groupKind,
        @ExposedFrom("asset_position.system_position")
        @Schema(requiredMode = RequiredMode.REQUIRED)
        Position systemPosition,
        @ExposedFrom("asset_position.up_participation")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Up-market participation rate (months the "
                + "market rose 1% or more, in KRW); two decimal places for a masked asset / 상승장 참여율(시장이 1% 이상 "
                + "오른 달, 원화). 가린 종목은 소수 2자리")
        BigDecimal upParticipation,
        @ExposedFrom("asset_position.down_participation")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Down-market participation rate (months the "
                + "market fell 1% or more, in KRW); two decimal places for a masked asset / 하락장 참여율(시장이 1% 이상 "
                + "빠진 달, 원화). 가린 종목은 소수 2자리")
        BigDecimal downParticipation,
        @ExposedFrom("asset_position.volatility")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Sample standard deviation of monthly "
                + "returns (not annualized); two decimal places for a masked asset / 월 수익률 표본 표준편차(연율화 안 함). "
                + "가린 종목은 소수 2자리")
        BigDecimal volatility,
        @ExposedFrom("asset_position.max_drawdown")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Maximum drawdown, 0 or less (−0.35 = −35%); two "
                + "decimal places for a masked asset / 최대 낙폭, 0 이하(−0.35 = −35%). 가린 종목은 소수 2자리")
        BigDecimal maxDrawdown,
        @ExposedFrom("season_asset_label.masked")
        @Schema(requiredMode = RequiredMode.REQUIRED, description = "True when the name and ticker are hidden until the "
                + "review / 복기까지 이름과 코드를 가렸으면 true")
        Boolean masked) {

    /** The real pool row as the season shows it: ids, names and indicators go through the season's view. */
    static SeasonPoolAssetDto of(PoolAssetDto row, SeasonNameView names) {
        long assetId = row.assetId();
        boolean masked = names.masked(assetId);
        return new SeasonPoolAssetDto(names.toPublic(assetId), row.market(), names.ticker(assetId, row.ticker()),
                names.displayName(assetId, row.name()), row.assetType(), row.returnBasis(), row.proxyIndexName(),
                row.groupId(), row.groupName(), row.groupKind(), row.systemPosition(), indicator(row.upParticipation(), masked),
                indicator(row.downParticipation(), masked), indicator(row.volatility(), masked),
                indicator(row.maxDrawdown(), masked), masked);
    }

    /** A masked asset's indicator is rounded to two decimal places and sent with the usual eight. */
    private static BigDecimal indicator(BigDecimal value, boolean masked) {
        return masked ? MoneyMath.exactRate(MoneyMath.round2(value)) : value;
    }
}

package antlab.season;

import antlab.asset.AssetPositionRepository;
import antlab.asset.PoolAssetDto;
import antlab.asset.PoolReadiness;
import antlab.season.label.SeasonAssetNames;
import antlab.season.label.SeasonNameView;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The pool of the season's own base date under the season's names. Season screens read this and never the season-less
 * pool, so a blind season never has to resolve an id against real names.
 */
@Service
public class SeasonPoolService {

    private static final Comparator<PoolAssetDto> REAL_ORDER = Comparator
            .comparing((PoolAssetDto a) -> a.market().name()).thenComparing(PoolAssetDto::ticker);

    private final SeasonQueryService seasons;
    private final AssetPositionRepository positions;
    private final SeasonAssetNames assetNames;

    public SeasonPoolService(SeasonQueryService seasons, AssetPositionRepository positions, SeasonAssetNames assetNames) {
        this.seasons = seasons;
        this.positions = positions;
        this.assetNames = assetNames;
    }

    @Transactional(readOnly = true)
    public SeasonPoolDto pool(Long seasonId) {
        Season season = seasons.find(seasonId);
        List<PoolAssetDto> rows = positions.findPoolByBaseDate(season.getBaseDate());
        PoolReadiness.require(rows, PoolAssetDto::unjudged);
        SeasonNameView names = assetNames.forSeason(season);
        List<SeasonPoolAssetDto> assets = (names.mode() == NameMode.REAL ? rows.stream().sorted(REAL_ORDER)
                : rows.stream().sorted(blindOrder(names))).map(r -> SeasonPoolAssetDto.of(r, names)).toList();
        return new SeasonPoolDto(names.mode(), assets);
    }

    /** Market, group name, position, then the shown name (label or ETF name), all by code unit; ids carry no order. */
    private static Comparator<PoolAssetDto> blindOrder(SeasonNameView names) {
        return Comparator.comparing((PoolAssetDto a) -> a.market().name()).thenComparing(PoolAssetDto::groupName)
                .thenComparing(PoolAssetDto::systemPosition)
                .thenComparing(a -> names.displayName(a.assetId(), a.name()));
    }
}

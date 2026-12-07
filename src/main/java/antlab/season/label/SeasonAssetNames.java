package antlab.season.label;

import antlab.season.NameMode;
import antlab.season.Season;
import antlab.season.SeasonRepository;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/** The one place that turns a season into its {@link SeasonNameView}. A REAL season never reads the label table. */
@Component
public class SeasonAssetNames {

    private final SeasonRepository seasons;
    private final SeasonAssetLabelRepository labels;

    public SeasonAssetNames(SeasonRepository seasons, SeasonAssetLabelRepository labels) {
        this.seasons = seasons;
        this.labels = labels;
    }

    public SeasonNameView forSeason(long seasonId) {
        return forSeason(seasons.findById(seasonId)
                .orElseThrow(() -> new IllegalStateException("the season does not exist")));
    }

    public SeasonNameView forSeason(Season season) {
        if (season.getNameMode() == NameMode.REAL) {
            return SeasonNameView.real();
        }
        Map<Long, SeasonAssetLabel> byAsset = new HashMap<>();
        Map<Long, SeasonAssetLabel> byPublic = new HashMap<>();
        for (SeasonAssetLabel row : labels.findBySeasonId(season.getId())) {
            byAsset.put(row.getAssetId(), row);
            byPublic.put((long) row.getPublicId(), row);
        }
        return SeasonNameView.blind(byAsset, byPublic);
    }
}

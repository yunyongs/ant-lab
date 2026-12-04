package antlab.season.label;

import antlab.common.persistence.AppendOnlyRepository;
import java.util.List;

/** Append-only repository of the labels of blind seasons: insert, and the rows of one season. */
public interface SeasonAssetLabelRepository extends AppendOnlyRepository<SeasonAssetLabel, SeasonAssetLabelId> {

    List<SeasonAssetLabel> findBySeasonId(Long seasonId);
}

package antlab.season.label;

import antlab.common.persistence.AppendOnlyRepository;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Append-only repository of the labels of blind seasons: insert, and the rows of one season. */
public interface SeasonAssetLabelRepository extends AppendOnlyRepository<SeasonAssetLabel, SeasonAssetLabelId> {

    List<SeasonAssetLabel> findBySeasonId(Long seasonId);

    /**
     * The masked assets of one season with their real market, ticker and name: the link a blind season hides. Only the review of a
     * finished season calls it (a name scan guards that); the order is the caller's.
     */
    @Query("""
            select new antlab.season.label.RevealedAssetLabelRow(l.publicId, l.label, a.market, a.ticker, a.name)
            from SeasonAssetLabel l join Asset a on a.id = l.assetId
            where l.seasonId = :seasonId and l.masked = true""")
    List<RevealedAssetLabelRow> findRevealedAssetLabels(@Param("seasonId") Long seasonId);
}

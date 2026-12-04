package antlab.season.label;

import java.io.Serializable;

/** Key of {@link SeasonAssetLabel}: the season and the real asset. */
public record SeasonAssetLabelId(Long seasonId, Long assetId) implements Serializable {
}

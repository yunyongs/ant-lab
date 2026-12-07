package antlab.asset;

import java.math.BigDecimal;

/** The base-date participation numbers of one asset; both are null when the asset has no judgement. */
public record AssetParticipation(Long assetId, BigDecimal upParticipation, BigDecimal downParticipation) {
}

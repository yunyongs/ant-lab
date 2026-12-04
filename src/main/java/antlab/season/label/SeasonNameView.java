package antlab.season.label;

import antlab.common.error.DomainException;
import antlab.common.error.ErrorCode;
import antlab.season.NameMode;
import java.util.Map;

/**
 * What one season calls its assets: the translation between real asset ids and season-scoped ids, and the shown name
 * and ticker. A REAL season is the identity. Computation always keeps real ids; only the presentation boundary calls this.
 */
public final class SeasonNameView {

    private static final SeasonNameView REAL = new SeasonNameView(NameMode.REAL, Map.of(), Map.of());

    private final NameMode mode;
    private final Map<Long, SeasonAssetLabel> byAsset;
    private final Map<Long, SeasonAssetLabel> byPublic;

    private SeasonNameView(NameMode mode, Map<Long, SeasonAssetLabel> byAsset, Map<Long, SeasonAssetLabel> byPublic) {
        this.mode = mode;
        this.byAsset = byAsset;
        this.byPublic = byPublic;
    }

    public static SeasonNameView real() {
        return REAL;
    }

    static SeasonNameView blind(Map<Long, SeasonAssetLabel> byAsset, Map<Long, SeasonAssetLabel> byPublic) {
        return new SeasonNameView(NameMode.BLIND, Map.copyOf(byAsset), Map.copyOf(byPublic));
    }

    public NameMode mode() {
        return mode;
    }

    /** The season-scoped id of a real asset id. A pool asset without a label row in a blind season is a data error. */
    public long toPublic(long assetId) {
        if (mode == NameMode.REAL) {
            return assetId;
        }
        return required(assetId).getPublicId();
    }

    /** The real asset id of a season-scoped id; an id the season does not know is {@code ASSET_NOT_IN_POOL}. */
    public long toInternal(long publicId) {
        if (mode == NameMode.REAL) {
            return publicId;
        }
        SeasonAssetLabel row = byPublic.get(publicId);
        if (row == null) {
            throw new DomainException(ErrorCode.ASSET_NOT_IN_POOL, "풀에 없는 종목이다");
        }
        return row.getAssetId();
    }

    /** Fails closed: in a blind season every asset has a label row, and a missing one is never answered with the real name. */
    private SeasonAssetLabel required(long assetId) {
        SeasonAssetLabel row = byAsset.get(assetId);
        if (row == null) {
            throw new IllegalStateException("the blind season has no label row for the asset");
        }
        return row;
    }

    /** The id no asset has: what an unknown season-scoped id of a request becomes, so the route's own refusal answers it. */
    public static final long UNKNOWN_ASSET = -1L;

    /** {@link #toPublic} for a nullable id (a feed item of an event or group has no asset). */
    public Long toPublic(Long assetId) {
        return assetId == null ? null : toPublic(assetId.longValue());
    }

    /**
     * The real asset id of a season-scoped id of a request. An id the season does not know becomes {@link #UNKNOWN_ASSET}, which
     * no price, holding or span has, so every route answers it with its own existing refusal at its own place in the check order.
     */
    public long toInternalOrUnknown(long publicId) {
        if (mode == NameMode.REAL) {
            return publicId;
        }
        SeasonAssetLabel row = byPublic.get(publicId);
        return row == null ? UNKNOWN_ASSET : row.getAssetId();
    }

    public boolean masked(long assetId) {
        return mode == NameMode.BLIND && required(assetId).isMasked();
    }

    /** The label of a masked asset, otherwise the real name the caller holds. */
    public String displayName(long assetId, String realName) {
        return masked(assetId) ? required(assetId).getLabel() : realName;
    }

    /** Null for a masked asset, otherwise the real ticker the caller holds. */
    public String ticker(long assetId, String realTicker) {
        return masked(assetId) ? null : realTicker;
    }
}

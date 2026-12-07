package antlab.season.label;

import antlab.common.persistence.CreatedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.springframework.data.domain.Persistable;

/**
 * Append-only: the label and the season-local id of one pool asset of a blind season. The rows are written once in the
 * season-start transaction and never change; the app role has no UPDATE or DELETE on the table. The key is assigned,
 * so the entity implements {@link Persistable}. The link from a label or season id to the real asset is the secret of
 * a blind season: only {@link SeasonAssetNames} (and later the review) read it.
 */
@Entity
@Immutable
@IdClass(SeasonAssetLabelId.class)
@Table(name = "season_asset_label")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SeasonAssetLabel extends CreatedEntity implements Persistable<SeasonAssetLabelId> {

    @Id
    @Column(name = "season_id", nullable = false)
    private Long seasonId;

    @Id
    @Column(name = "asset_id", nullable = false)
    private Long assetId;

    @Column(name = "public_id", nullable = false)
    private int publicId;

    @Column(name = "label", length = 60, nullable = true)
    private String label;

    @Column(name = "masked", nullable = false)
    private boolean masked;

    @Transient
    private boolean fresh = true;

    public SeasonAssetLabel(long seasonId, long assetId, int publicId, String label) {
        this.seasonId = seasonId;
        this.assetId = assetId;
        this.publicId = publicId;
        this.label = label;
        this.masked = label != null;
    }

    @Override
    public SeasonAssetLabelId getId() {
        return new SeasonAssetLabelId(seasonId, assetId);
    }

    @Override
    public boolean isNew() {
        return fresh;
    }

    @PostPersist
    @PostLoad
    void markNotNew() {
        this.fresh = false;
    }
}

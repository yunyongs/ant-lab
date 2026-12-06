package antlab.season.label;

import antlab.asset.Market;
import antlab.asset.Position;

/**
 * One masked asset of a finished blind season with its real identity; read only by the review of a finished season.
 * {@code systemPosition} is the base-date judgement the label was built from.
 */
public record RevealedAssetLabelRow(int publicId, String label, Market market, String ticker, String name,
        Position systemPosition) {
}

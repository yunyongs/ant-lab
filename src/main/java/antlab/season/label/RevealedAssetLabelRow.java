package antlab.season.label;

import antlab.asset.Market;

/** One masked asset of a finished blind season with its real identity; read only by the review of a finished season. */
public record RevealedAssetLabelRow(int publicId, String label, Market market, String ticker, String name) {
}

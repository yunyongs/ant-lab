package antlab.season;

/**
 * How a season shows individual stocks — season.name_mode, fixed at start. Constants match ck_season_name_mode letter
 * for letter (EnumCheckContractTest compares them).
 */
public enum NameMode {
    /** Today's pool names and tickers, each on its own real history. */
    REAL,
    /** Individual stocks under role labels and every pool asset under a per-season id until the review. */
    BLIND
}

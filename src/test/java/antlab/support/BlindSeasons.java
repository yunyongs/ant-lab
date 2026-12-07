package antlab.support;

import org.springframework.jdbc.core.JdbcTemplate;

/** Test helper: turns a started real-name season into a blind one with label rows, as the season start would have written them. */
public final class BlindSeasons {

    private BlindSeasons() {
    }

    /**
     * Sets the mode and writes one label row per asset that has a turn-0 price: stocks get a made-up label, ETFs none. The ids are
     * 1,000,007 and up in steps of 7, so they never equal a real asset id.
     */
    public static void makeBlind(JdbcTemplate jdbc, long seasonId) {
        jdbc.update("UPDATE season SET name_mode = 'BLIND', label_rule_version = 'lbl-v1' WHERE id = ?", seasonId);
        jdbc.update("""
                INSERT INTO season_asset_label (season_id, asset_id, public_id, label, masked)
                SELECT ?, a.id, (1000000 + row_number() OVER (ORDER BY a.id) * 7)::int,
                       CASE WHEN a.asset_type = 'STOCK' THEN '테스트 이름표 ' || row_number() OVER (ORDER BY a.id) END,
                       a.asset_type = 'STOCK'
                FROM asset a WHERE a.id IN (SELECT asset_id FROM turn_price WHERE season_id = ? AND turn_no = 0)""",
                seasonId, seasonId);
    }
}

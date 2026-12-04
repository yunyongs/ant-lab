package antlab.dbrole;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * season_asset_label is insert-only for the app role (class APPEND in afterMigrate.sql): the label of a blind season never
 * changes, and the role refuses UPDATE and DELETE itself, not only the code.
 */
class SeasonAssetLabelGrantTest {

    private static final RoleTestServer SERVER = RoleTestServer.scripts();

    private static String sqlState(JdbcTemplate jdbc, String sql) {
        try (Connection c = jdbc.getDataSource().getConnection(); Statement s = c.createStatement()) {
            s.execute(sql);
            return "no error";
        } catch (SQLException e) {
            return e.getSQLState();
        }
    }

    @Test
    void theAppRoleCanInsertAndSelectButNotUpdateOrDeleteLabels() throws SQLException {
        try (RoleTestServer.Db db = new RoleTestServer.Db(SERVER, "label_grant")) {
            SERVER.runRoleScript(db.name);
            SERVER.setPasswords(db.name);
            SERVER.migrate(db.name, "antlab_owner", true);
            JdbcTemplate owner = db.superuser();
            owner.update("INSERT INTO member (email, name, password) VALUES ('player@example.invalid', 'p1', '!')");
            owner.update("INSERT INTO asset_group (code, name, kind) VALUES ('T', 'test group', 'SECTOR')");
            owner.update("""
                    INSERT INTO asset (market, ticker, name, asset_type, currency, asset_group_id, listed_on, return_basis)
                    VALUES ('KR', '000001', 'name', 'STOCK', 'KRW', (SELECT id FROM asset_group), DATE '2000-01-04', 'PRICE')""");
            owner.update("""
                    INSERT INTO season (member_id, status, path_length, current_turn_no, seed, engine_version, data_snapshot_date,
                        base_date, initial_cash, fee_rate_kr, fee_rate_us, fx_spread_rate, risk_limit,
                        start_goalkeeper, start_defender, start_midfielder, start_forward,
                        current_goalkeeper, current_defender, current_midfielder, current_forward, name_mode, label_rule_version)
                    VALUES ((SELECT id FROM member), 'IN_PROGRESS', 12, 0, 1, 'test', '2020-01-31', '2020-01-31', 10000000,
                        0.001, 0.001, 0.004, -0.20, 10, 30, 40, 20, 10, 30, 40, 20, 'BLIND', 'lbl-v1')""");

            JdbcTemplate app = db.as("antlab_app");
            assertThat(sqlState(app, "INSERT INTO season_asset_label (season_id, asset_id, public_id, label, masked) "
                    + "SELECT s.id, a.id, 1000000, 'L', true FROM season s, asset a")).isEqualTo("no error");
            assertThat(sqlState(app, "SELECT * FROM season_asset_label")).isEqualTo("no error");
            assertThat(sqlState(app, "UPDATE season_asset_label SET label = 'M'")).isEqualTo("42501");
            assertThat(sqlState(app, "UPDATE season_asset_label SET public_id = public_id")).isEqualTo("42501");
            assertThat(sqlState(app, "DELETE FROM season_asset_label")).isEqualTo("42501");
            assertThat(sqlState(app, "TRUNCATE season_asset_label")).isEqualTo("42501");
            assertThat(owner.queryForObject("SELECT label FROM season_asset_label", String.class)).isEqualTo("L");
        }
    }
}

package cu.labiofam.server.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import cu.labiofam.server.config.Config;

public final class Database {
    private Database() { }

    public static Connection connect() throws SQLException {
        String defaultUrl = "jdbc:postgresql://127.0.0.1:5433/labiofam";
        String url = Config.value("LABIOFAM_DB_URL", defaultUrl);
        String user = Config.value("LABIOFAM_DB_USER", "labiofam");
        String password = Config.value("LABIOFAM_DB_PASSWORD", "labiofam");

        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException ex) {
            // If default 5433 failed and no explicit URL was set, attempt standard 5432
            if (url.equals(defaultUrl)) {
                try {
                    return DriverManager.getConnection("jdbc:postgresql://127.0.0.1:5432/labiofam", user, password);
                } catch (SQLException ignored) {
                    // rethrow original exception
                }
            }
            throw ex;
        }
    }
}

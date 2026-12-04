package database;

import exception.DatabaseException;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

// LAYER: Database (MySQL) - connection factory
public final class DBConnection {

    private static final Logger LOG = Logger.getLogger(DBConnection.class.getName());

    // Defaults used when db.properties is missing a key.
    private static final String DEFAULT_URL  = "jdbc:mysql://localhost:3306/medicord"; // URL
    private static final String DEFAULT_USER = "root";                                  // USER
    private static final String DEFAULT_PASS = "";                                      // PASSWORD

    private static final Properties CONFIG = loadConfig();

    private DBConnection() {}

    private static Properties loadConfig() {
        Properties p = new Properties();
        try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                p.load(in);
            } else {
                LOG.warning("db.properties not found on the classpath; using built-in defaults.");
            }
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "Could not read db.properties; using built-in defaults.", e);
        }
        return p;
    }

    /** Opens a new connection. Callers must close it (try-with-resources). */
    public static Connection getConnection() {
        try {
            return DriverManager.getConnection(
                    CONFIG.getProperty("db.url", DEFAULT_URL),
                    CONFIG.getProperty("db.user", DEFAULT_USER),
                    CONFIG.getProperty("db.password", DEFAULT_PASS));
        } catch (SQLException e) {
            String msg = "Unable to connect to the MySQL database.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }

    /** Used by Main at startup: succeeds or throws DatabaseException. */
    public static void testConnection() {
        try (Connection c = getConnection()) {
            LOG.info("MySQL connection OK: " + (c != null));
        } catch (SQLException e) {
            String msg = "Unable to connect to the MySQL database.";
            LOG.log(Level.SEVERE, msg, e);
            throw new DatabaseException(msg, e);
        }
    }
}

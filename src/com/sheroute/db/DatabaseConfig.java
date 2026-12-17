package com.sheroute.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * JDBC database connection manager for MySQL ({@code sheroute_db}).
 */
public final class DatabaseConfig {
    private static final String PROPERTIES_FILE = "db.properties";
    private static final Properties PROPS = loadProperties();

    private DatabaseConfig() {
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream in = new FileInputStream(PROPERTIES_FILE)) {
            props.load(in);
        } catch (IOException ignored) {
            // Fall back to defaults if db.properties is not in working directory
        }
        return props;
    }

    public static String getJdbcUrl() {
        String host = PROPS.getProperty("db.host", "127.0.0.1").trim();
        String port = PROPS.getProperty("db.port", "3306").trim();
        String dbName = PROPS.getProperty("db.name", "sheroute_db").trim();
        return String.format(
                "jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                host, port, dbName
        );
    }

    public static Connection getConnection() throws SQLException {
        String user = PROPS.getProperty("db.user", "root").trim();
        String password = PROPS.getProperty("db.password", "");
        return DriverManager.getConnection(getJdbcUrl(), user, password);
    }

    public static String testConnection() {
        try (Connection conn = getConnection()) {
            if (conn != null && !conn.isClosed()) {
                return "Connected to MySQL (" + PROPS.getProperty("db.name", "sheroute_db") + ")";
            }
            return "Connection failed: closed connection.";
        } catch (SQLException e) {
            return "MySQL connection error: " + e.getMessage();
        }
    }
}

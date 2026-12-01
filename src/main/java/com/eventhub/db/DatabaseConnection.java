package com.eventhub.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Creates JDBC connections to MySQL.
 *
 * Credentials are NOT written in the Java code. They are read from (first match wins):
 *   1. JVM system properties   e.g.  -DDB_PASSWORD=secret
 *   2. Environment variables   e.g.  DB_PASSWORD=secret
 *   3. The file db.properties in the project folder (see db.properties.example)
 *   4. The default values below (root user, empty password)
 */
public class DatabaseConnection {

    private static final String CONFIG_FILE = "db.properties";
    private static final Properties FILE_SETTINGS = loadConfigFile();

    private static final String URL = setting("DB_URL",
            "jdbc:mysql://localhost:3306/event_registration_db?useSSL=false&allowPublicKeyRetrieval=true");
    private static final String USER = setting("DB_USER", "root");
    private static final String PASSWORD = setting("DB_PASSWORD", "");

    /** Opens a new connection. Always close it (try-with-resources does this for us). */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /** Reads a setting from system properties, environment variables, db.properties, then the default. */
    private static String setting(String name, String defaultValue) {
        String value = System.getProperty(name);
        if (value == null) {
            value = System.getenv(name);
        }
        if (value == null) {
            value = FILE_SETTINGS.getProperty(name);
        }
        return (value == null) ? defaultValue : value.trim();
    }

    /** Loads db.properties from the folder the app is started in. A missing file is fine. */
    private static Properties loadConfigFile() {
        Properties properties = new Properties();
        try (InputStream in = new FileInputStream(CONFIG_FILE)) {
            properties.load(in);
        } catch (IOException e) {
            // No db.properties file: environment variables or defaults are used instead
        }
        return properties;
    }
}

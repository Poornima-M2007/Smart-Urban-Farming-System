package com.urbanfarming.database;

import com.urbanfarming.exceptions.DatabaseException;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Loads and stores JDBC database configuration from classpath properties,
 * with optional environment variable overrides for credentials.
 */
public class DatabaseConfig {

    public static final String DEFAULT_PROPERTIES_RESOURCE = "/db.properties";

    private final String driver;
    private final String url;
    private final String username;
    private final String password;

    public DatabaseConfig(String driver, String url, String username, String password) {
        this.driver = driver;
        this.url = url;
        this.username = username;
        this.password = password;
    }

    public static DatabaseConfig loadDefault() throws DatabaseException {
        return loadFromResource(DEFAULT_PROPERTIES_RESOURCE);
    }

    public static DatabaseConfig loadFromResource(String resourcePath) throws DatabaseException {
        Properties props = new Properties();
        try (InputStream in = DatabaseConfig.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new DatabaseException("Database configuration resource not found: " + resourcePath);
            }
            props.load(in);
        } catch (IOException e) {
            throw new DatabaseException("Failed to load database configuration from " + resourcePath, e);
        }

        String driver = props.getProperty("db.driver", "com.mysql.cj.jdbc.Driver").trim();
        String url = resolveOverride("URBAN_FARMING_DB_URL", props.getProperty("db.url", "")).trim();
        String username = resolveOverride("URBAN_FARMING_DB_USER", props.getProperty("db.username", "")).trim();
        String password = resolveOverride("URBAN_FARMING_DB_PASSWORD", props.getProperty("db.password", ""));

        if (url.isEmpty()) {
            throw new DatabaseException("Database URL (db.url) is not configured.");
        }
        return new DatabaseConfig(driver, url, username, password);
    }

    private static String resolveOverride(String envKey, String fallback) {
        String envValue = System.getenv(envKey);
        return (envValue != null && !envValue.isBlank()) ? envValue : (fallback != null ? fallback : "");
    }

    public String getDriver() {
        return driver;
    }

    public String getUrl() {
        return url;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }
}

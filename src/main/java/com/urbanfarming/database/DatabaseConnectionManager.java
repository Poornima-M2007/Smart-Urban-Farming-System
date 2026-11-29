package com.urbanfarming.database;

import com.urbanfarming.exceptions.DatabaseException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * JDBC implementation of {@link ConnectionProvider} backed by {@link DatabaseConfig}.
 */
public class DatabaseConnectionManager implements ConnectionProvider {

    private final DatabaseConfig config;

    public DatabaseConnectionManager(DatabaseConfig config) throws DatabaseException {
        if (config == null) {
            throw new DatabaseException("DatabaseConfig must not be null.");
        }
        this.config = config;
        try {
            if (config.getDriver() != null && !config.getDriver().isBlank()) {
                Class.forName(config.getDriver());
            }
        } catch (ClassNotFoundException e) {
            throw new DatabaseException("MySQL JDBC driver not found: " + config.getDriver(), e);
        }
    }

    @Override
    public Connection getConnection() throws DatabaseException {
        try {
            return DriverManager.getConnection(config.getUrl(), config.getUsername(), config.getPassword());
        } catch (SQLException e) {
            throw new DatabaseException("Unable to establish database connection: " + e.getMessage(), e);
        }
    }

    public boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (DatabaseException | SQLException e) {
            return false;
        }
    }
}

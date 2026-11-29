package com.urbanfarming.database;

import com.urbanfarming.exceptions.DatabaseException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

/**
 * Executes the DDL statements in {@code /schema.sql} on application startup
 * to ensure required database tables exist.
 */
public class DatabaseInitializer {

    public static final String DEFAULT_SCHEMA_RESOURCE = "/schema.sql";

    private final ConnectionProvider connectionProvider;

    public DatabaseInitializer(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    public void initializeSchema() throws DatabaseException {
        initializeSchema(DEFAULT_SCHEMA_RESOURCE);
    }

    public void initializeSchema(String schemaResourcePath) throws DatabaseException {
        String sqlScript = loadSchemaSql(schemaResourcePath);
        String[] statements = sqlScript.split(";");

        try (Connection conn = connectionProvider.getConnection();
             Statement stmt = conn.createStatement()) {
            for (String rawStatement : statements) {
                String trimmed = rawStatement.trim();
                if (!trimmed.isEmpty()) {
                    stmt.execute(trimmed);
                }
            }
            ensureSimulatedColumnExists(conn, stmt);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to initialize database schema: " + e.getMessage(), e);
        }
    }

    private void ensureSimulatedColumnExists(Connection conn, Statement stmt) throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet cols = meta.getColumns(conn.getCatalog(), null, "sensor_readings", "simulated")) {
            if (!cols.next()) {
                stmt.execute("ALTER TABLE sensor_readings ADD COLUMN simulated BOOLEAN NOT NULL DEFAULT FALSE");
            }
        }
    }

    private String loadSchemaSql(String resourcePath) throws DatabaseException {
        try (InputStream in = DatabaseInitializer.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new DatabaseException("Schema SQL resource not found: " + resourcePath);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                return reader.lines()
                        .filter(line -> !line.trim().startsWith("--"))
                        .collect(Collectors.joining("\n"));
            }
        } catch (IOException e) {
            throw new DatabaseException("Failed to read schema SQL resource: " + resourcePath, e);
        }
    }
}

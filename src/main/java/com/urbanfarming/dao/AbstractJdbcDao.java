package com.urbanfarming.dao;

import com.urbanfarming.database.ConnectionProvider;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.BaseEntity;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Abstract JDBC base DAO encapsulating connection acquisition, statement execution,
 * generated-key extraction, and result mapping to avoid duplicated JDBC boilerplate.
 *
 * @param <T> entity type extending {@link BaseEntity}
 */
public abstract class AbstractJdbcDao<T extends BaseEntity> implements GenericDao<T, Integer> {

    @FunctionalInterface
    protected interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    protected final ConnectionProvider connectionProvider;

    protected AbstractJdbcDao(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    protected abstract T mapRow(ResultSet rs) throws SQLException;

    protected int executeInsert(String sql, StatementBinder binder) throws DatabaseException {
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (binder != null) {
                binder.bind(ps);
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new DatabaseException("Insert succeeded but no generated primary key was returned.");
        } catch (SQLException e) {
            throw new DatabaseException("Database insert failed: " + e.getMessage(), e);
        }
    }

    protected int executeUpdate(String sql, StatementBinder binder) throws DatabaseException {
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (binder != null) {
                binder.bind(ps);
            }
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Database update failed: " + e.getMessage(), e);
        }
    }

    protected List<T> queryList(String sql, StatementBinder binder) throws DatabaseException {
        List<T> results = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (binder != null) {
                binder.bind(ps);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
            return results;
        } catch (SQLException e) {
            throw new DatabaseException("Database query failed: " + e.getMessage(), e);
        }
    }

    protected Optional<T> queryOne(String sql, StatementBinder binder) throws DatabaseException {
        List<T> items = queryList(sql, binder);
        return items.isEmpty() ? Optional.empty() : Optional.of(items.get(0));
    }

    protected boolean deleteByIdFromTable(String tableName, int id) throws DatabaseException {
        String sql = "DELETE FROM " + tableName + " WHERE id = ?";
        return executeUpdate(sql, ps -> ps.setInt(1, id)) > 0;
    }

    protected Timestamp toTimestamp(LocalDateTime dateTime) {
        return Timestamp.valueOf(dateTime != null ? dateTime : LocalDateTime.now());
    }

    protected LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp != null ? timestamp.toLocalDateTime() : LocalDateTime.now();
    }
}

package com.urbanfarming.dao;

import com.urbanfarming.database.ConnectionProvider;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.Alert;
import com.urbanfarming.model.AlertSeverity;
import com.urbanfarming.model.AlertType;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link AlertDao}.
 */
public class JdbcAlertDao extends AbstractJdbcDao<Alert> implements AlertDao {

    public JdbcAlertDao(ConnectionProvider connectionProvider) {
        super(connectionProvider);
    }

    @Override
    public Alert save(Alert alert) throws DatabaseException {
        String sql = "INSERT INTO alerts (crop_id, alert_type, severity, message, acknowledged, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        int generatedId = executeInsert(sql, ps -> {
            ps.setInt(1, alert.getCropId());
            ps.setString(2, alert.getAlertType().name());
            ps.setString(3, alert.getSeverity().name());
            ps.setString(4, alert.getMessage());
            ps.setBoolean(5, alert.isAcknowledged());
            ps.setTimestamp(6, toTimestamp(alert.getCreatedAt()));
        });
        alert.setId(generatedId);
        return alert;
    }

    @Override
    public Optional<Alert> findById(Integer id) throws DatabaseException {
        String sql = "SELECT * FROM alerts WHERE id = ?";
        return queryOne(sql, ps -> ps.setInt(1, id));
    }

    @Override
    public List<Alert> findAll() throws DatabaseException {
        String sql = "SELECT * FROM alerts ORDER BY created_at DESC, id DESC";
        return queryList(sql, null);
    }

    @Override
    public List<Alert> findByCropId(int cropId) throws DatabaseException {
        String sql = "SELECT * FROM alerts WHERE crop_id = ? ORDER BY created_at DESC, id DESC";
        return queryList(sql, ps -> ps.setInt(1, cropId));
    }

    @Override
    public List<Alert> findUnacknowledged() throws DatabaseException {
        String sql = "SELECT * FROM alerts WHERE acknowledged = FALSE ORDER BY created_at DESC, id DESC";
        return queryList(sql, null);
    }

    @Override
    public boolean markAcknowledged(int alertId) throws DatabaseException {
        String sql = "UPDATE alerts SET acknowledged = TRUE WHERE id = ?";
        return executeUpdate(sql, ps -> ps.setInt(1, alertId)) > 0;
    }

    @Override
    public boolean existsUnacknowledged(int cropId, AlertType alertType) throws DatabaseException {
        String sql = "SELECT * FROM alerts WHERE crop_id = ? AND alert_type = ? AND acknowledged = FALSE LIMIT 1";
        return queryOne(sql, ps -> {
            ps.setInt(1, cropId);
            ps.setString(2, alertType.name());
        }).isPresent();
    }

    @Override
    public boolean update(Alert alert) throws DatabaseException {
        String sql = "UPDATE alerts SET crop_id = ?, alert_type = ?, severity = ?, "
                + "message = ?, acknowledged = ? WHERE id = ?";
        int rows = executeUpdate(sql, ps -> {
            ps.setInt(1, alert.getCropId());
            ps.setString(2, alert.getAlertType().name());
            ps.setString(3, alert.getSeverity().name());
            ps.setString(4, alert.getMessage());
            ps.setBoolean(5, alert.isAcknowledged());
            ps.setInt(6, alert.getId());
        });
        return rows > 0;
    }

    @Override
    public boolean deleteById(Integer id) throws DatabaseException {
        return deleteByIdFromTable("alerts", id);
    }

    @Override
    protected Alert mapRow(ResultSet rs) throws SQLException {
        return new Alert(
                rs.getInt("id"),
                toLocalDateTime(rs.getTimestamp("created_at")),
                rs.getInt("crop_id"),
                AlertType.valueOf(rs.getString("alert_type")),
                AlertSeverity.valueOf(rs.getString("severity")),
                rs.getString("message"),
                rs.getBoolean("acknowledged")
        );
    }
}

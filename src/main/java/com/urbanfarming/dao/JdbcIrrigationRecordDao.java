package com.urbanfarming.dao;

import com.urbanfarming.database.ConnectionProvider;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.IrrigationRecord;
import com.urbanfarming.model.IrrigationStatus;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link IrrigationRecordDao}.
 */
public class JdbcIrrigationRecordDao extends AbstractJdbcDao<IrrigationRecord> implements IrrigationRecordDao {

    public JdbcIrrigationRecordDao(ConnectionProvider connectionProvider) {
        super(connectionProvider);
    }

    @Override
    public IrrigationRecord save(IrrigationRecord record) throws DatabaseException {
        String sql = "INSERT INTO irrigation_records (crop_id, water_amount_liters, method, status, "
                + "irrigated_at, notes, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
        int generatedId = executeInsert(sql, ps -> {
            ps.setInt(1, record.getCropId());
            ps.setDouble(2, record.getWaterAmountLiters());
            ps.setString(3, record.getMethod());
            ps.setString(4, record.getStatus().name());
            ps.setTimestamp(5, toTimestamp(record.getIrrigatedAt()));
            ps.setString(6, record.getNotes());
            ps.setTimestamp(7, toTimestamp(record.getCreatedAt()));
        });
        record.setId(generatedId);
        return record;
    }

    @Override
    public Optional<IrrigationRecord> findById(Integer id) throws DatabaseException {
        String sql = "SELECT * FROM irrigation_records WHERE id = ?";
        return queryOne(sql, ps -> ps.setInt(1, id));
    }

    @Override
    public List<IrrigationRecord> findAll() throws DatabaseException {
        String sql = "SELECT * FROM irrigation_records ORDER BY irrigated_at DESC, id DESC";
        return queryList(sql, null);
    }

    @Override
    public List<IrrigationRecord> findByCropId(int cropId) throws DatabaseException {
        String sql = "SELECT * FROM irrigation_records WHERE crop_id = ? ORDER BY irrigated_at DESC, id DESC";
        return queryList(sql, ps -> ps.setInt(1, cropId));
    }

    @Override
    public boolean update(IrrigationRecord record) throws DatabaseException {
        String sql = "UPDATE irrigation_records SET crop_id = ?, water_amount_liters = ?, method = ?, "
                + "status = ?, irrigated_at = ?, notes = ? WHERE id = ?";
        int rows = executeUpdate(sql, ps -> {
            ps.setInt(1, record.getCropId());
            ps.setDouble(2, record.getWaterAmountLiters());
            ps.setString(3, record.getMethod());
            ps.setString(4, record.getStatus().name());
            ps.setTimestamp(5, toTimestamp(record.getIrrigatedAt()));
            ps.setString(6, record.getNotes());
            ps.setInt(7, record.getId());
        });
        return rows > 0;
    }

    @Override
    public boolean deleteById(Integer id) throws DatabaseException {
        return deleteByIdFromTable("irrigation_records", id);
    }

    @Override
    protected IrrigationRecord mapRow(ResultSet rs) throws SQLException {
        return new IrrigationRecord(
                rs.getInt("id"),
                toLocalDateTime(rs.getTimestamp("created_at")),
                rs.getInt("crop_id"),
                rs.getDouble("water_amount_liters"),
                rs.getString("method"),
                IrrigationStatus.valueOf(rs.getString("status")),
                toLocalDateTime(rs.getTimestamp("irrigated_at")),
                rs.getString("notes")
        );
    }
}

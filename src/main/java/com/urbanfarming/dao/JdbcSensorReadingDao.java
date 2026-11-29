package com.urbanfarming.dao;

import com.urbanfarming.database.ConnectionProvider;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.SensorReading;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link SensorReadingDao}.
 */
public class JdbcSensorReadingDao extends AbstractJdbcDao<SensorReading> implements SensorReadingDao {

    public JdbcSensorReadingDao(ConnectionProvider connectionProvider) {
        super(connectionProvider);
    }

    @Override
    public SensorReading save(SensorReading reading) throws DatabaseException {
        String sql = "INSERT INTO sensor_readings (crop_id, temperature_celsius, humidity_percent, "
                + "soil_moisture_percent, light_intensity_lux, simulated, recorded_at, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        int generatedId = executeInsert(sql, ps -> {
            ps.setInt(1, reading.getCropId());
            ps.setDouble(2, reading.getTemperatureCelsius());
            ps.setDouble(3, reading.getHumidityPercent());
            ps.setDouble(4, reading.getSoilMoisturePercent());
            ps.setDouble(5, reading.getLightIntensityLux());
            ps.setBoolean(6, reading.isSimulated());
            ps.setTimestamp(7, toTimestamp(reading.getRecordedAt()));
            ps.setTimestamp(8, toTimestamp(reading.getCreatedAt()));
        });
        reading.setId(generatedId);
        return reading;
    }

    @Override
    public Optional<SensorReading> findById(Integer id) throws DatabaseException {
        String sql = "SELECT * FROM sensor_readings WHERE id = ?";
        return queryOne(sql, ps -> ps.setInt(1, id));
    }

    @Override
    public List<SensorReading> findAll() throws DatabaseException {
        String sql = "SELECT * FROM sensor_readings ORDER BY recorded_at DESC, id DESC";
        return queryList(sql, null);
    }

    @Override
    public List<SensorReading> findByCropId(int cropId) throws DatabaseException {
        String sql = "SELECT * FROM sensor_readings WHERE crop_id = ? ORDER BY recorded_at DESC, id DESC";
        return queryList(sql, ps -> ps.setInt(1, cropId));
    }

    @Override
    public Optional<SensorReading> findLatestByCropId(int cropId) throws DatabaseException {
        String sql = "SELECT * FROM sensor_readings WHERE crop_id = ? ORDER BY recorded_at DESC, id DESC LIMIT 1";
        return queryOne(sql, ps -> ps.setInt(1, cropId));
    }

    @Override
    public List<SensorReading> findLatestForAllCrops() throws DatabaseException {
        String sql = "SELECT sr.* FROM sensor_readings sr "
                + "INNER JOIN (SELECT crop_id, MAX(id) AS max_id FROM sensor_readings GROUP BY crop_id) latest "
                + "ON sr.id = latest.max_id ORDER BY sr.crop_id ASC";
        return queryList(sql, null);
    }

    @Override
    public boolean update(SensorReading reading) throws DatabaseException {
        String sql = "UPDATE sensor_readings SET crop_id = ?, temperature_celsius = ?, humidity_percent = ?, "
                + "soil_moisture_percent = ?, light_intensity_lux = ?, simulated = ?, recorded_at = ? WHERE id = ?";
        int rows = executeUpdate(sql, ps -> {
            ps.setInt(1, reading.getCropId());
            ps.setDouble(2, reading.getTemperatureCelsius());
            ps.setDouble(3, reading.getHumidityPercent());
            ps.setDouble(4, reading.getSoilMoisturePercent());
            ps.setDouble(5, reading.getLightIntensityLux());
            ps.setBoolean(6, reading.isSimulated());
            ps.setTimestamp(7, toTimestamp(reading.getRecordedAt()));
            ps.setInt(8, reading.getId());
        });
        return rows > 0;
    }

    @Override
    public boolean deleteById(Integer id) throws DatabaseException {
        return deleteByIdFromTable("sensor_readings", id);
    }

    @Override
    protected SensorReading mapRow(ResultSet rs) throws SQLException {
        return new SensorReading(
                rs.getInt("id"),
                toLocalDateTime(rs.getTimestamp("created_at")),
                rs.getInt("crop_id"),
                rs.getDouble("temperature_celsius"),
                rs.getDouble("humidity_percent"),
                rs.getDouble("soil_moisture_percent"),
                rs.getDouble("light_intensity_lux"),
                rs.getBoolean("simulated"),
                toLocalDateTime(rs.getTimestamp("recorded_at"))
        );
    }
}

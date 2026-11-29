package com.urbanfarming.dao;

import com.urbanfarming.database.ConnectionProvider;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.Crop;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link CropDao}.
 */
public class JdbcCropDao extends AbstractJdbcDao<Crop> implements CropDao {

    public JdbcCropDao(ConnectionProvider connectionProvider) {
        super(connectionProvider);
    }

    @Override
    public Crop save(Crop crop) throws DatabaseException {
        String sql = "INSERT INTO crops (name, variety, optimal_temp_min, optimal_temp_max, "
                + "optimal_humidity_min, optimal_humidity_max, optimal_moisture_min, optimal_moisture_max, "
                + "planted_date, notes, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        int generatedId = executeInsert(sql, ps -> {
            ps.setString(1, crop.getName());
            ps.setString(2, crop.getVariety());
            ps.setDouble(3, crop.getOptimalTempMin());
            ps.setDouble(4, crop.getOptimalTempMax());
            ps.setDouble(5, crop.getOptimalHumidityMin());
            ps.setDouble(6, crop.getOptimalHumidityMax());
            ps.setDouble(7, crop.getOptimalMoistureMin());
            ps.setDouble(8, crop.getOptimalMoistureMax());
            LocalDate planted = crop.getPlantedDate();
            ps.setDate(9, planted != null ? Date.valueOf(planted) : null);
            ps.setString(10, crop.getNotes());
            ps.setTimestamp(11, toTimestamp(crop.getCreatedAt()));
        });
        crop.setId(generatedId);
        return crop;
    }

    @Override
    public Optional<Crop> findById(Integer id) throws DatabaseException {
        String sql = "SELECT * FROM crops WHERE id = ?";
        return queryOne(sql, ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<Crop> findByName(String name) throws DatabaseException {
        String sql = "SELECT * FROM crops WHERE LOWER(name) = LOWER(?) LIMIT 1";
        return queryOne(sql, ps -> ps.setString(1, name));
    }

    @Override
    public List<Crop> findAll() throws DatabaseException {
        String sql = "SELECT * FROM crops ORDER BY id ASC";
        return queryList(sql, null);
    }

    @Override
    public boolean update(Crop crop) throws DatabaseException {
        String sql = "UPDATE crops SET name = ?, variety = ?, optimal_temp_min = ?, optimal_temp_max = ?, "
                + "optimal_humidity_min = ?, optimal_humidity_max = ?, optimal_moisture_min = ?, "
                + "optimal_moisture_max = ?, planted_date = ?, notes = ? WHERE id = ?";
        int rows = executeUpdate(sql, ps -> {
            ps.setString(1, crop.getName());
            ps.setString(2, crop.getVariety());
            ps.setDouble(3, crop.getOptimalTempMin());
            ps.setDouble(4, crop.getOptimalTempMax());
            ps.setDouble(5, crop.getOptimalHumidityMin());
            ps.setDouble(6, crop.getOptimalHumidityMax());
            ps.setDouble(7, crop.getOptimalMoistureMin());
            ps.setDouble(8, crop.getOptimalMoistureMax());
            LocalDate planted = crop.getPlantedDate();
            ps.setDate(9, planted != null ? Date.valueOf(planted) : null);
            ps.setString(10, crop.getNotes());
            ps.setInt(11, crop.getId());
        });
        return rows > 0;
    }

    @Override
    public boolean deleteById(Integer id) throws DatabaseException {
        return deleteByIdFromTable("crops", id);
    }

    @Override
    protected Crop mapRow(ResultSet rs) throws SQLException {
        Date plantedSqlDate = rs.getDate("planted_date");
        return new Crop(
                rs.getInt("id"),
                toLocalDateTime(rs.getTimestamp("created_at")),
                rs.getString("name"),
                rs.getString("variety"),
                rs.getDouble("optimal_temp_min"),
                rs.getDouble("optimal_temp_max"),
                rs.getDouble("optimal_humidity_min"),
                rs.getDouble("optimal_humidity_max"),
                rs.getDouble("optimal_moisture_min"),
                rs.getDouble("optimal_moisture_max"),
                plantedSqlDate != null ? plantedSqlDate.toLocalDate() : null,
                rs.getString("notes")
        );
    }
}

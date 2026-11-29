package com.urbanfarming.dao;

import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.SensorReading;

import java.util.List;
import java.util.Optional;

/**
 * Data access contract for {@link SensorReading} entities.
 */
public interface SensorReadingDao extends GenericDao<SensorReading, Integer> {

    List<SensorReading> findByCropId(int cropId) throws DatabaseException;

    Optional<SensorReading> findLatestByCropId(int cropId) throws DatabaseException;

    List<SensorReading> findLatestForAllCrops() throws DatabaseException;
}

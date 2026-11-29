package com.urbanfarming.service;

import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.exceptions.InvalidSensorReadingException;
import com.urbanfarming.model.SensorReading;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Service contract for recording and querying microclimate sensor readings.
 */
public interface MonitoringService {

    SensorReading recordReading(SensorReading reading)
            throws InvalidSensorReadingException, DatabaseException;

    SensorReading generateSimulatedReading(int cropId)
            throws InvalidSensorReadingException, DatabaseException;

    List<SensorReading> getReadingsForCrop(int cropId) throws DatabaseException;

    List<SensorReading> getAllReadings() throws DatabaseException;

    Optional<SensorReading> getLatestReadingForCrop(int cropId) throws DatabaseException;

    Map<Integer, SensorReading> getLatestReadingsByCrop() throws DatabaseException;
}

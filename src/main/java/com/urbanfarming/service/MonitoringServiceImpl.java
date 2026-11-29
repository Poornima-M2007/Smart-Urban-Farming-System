package com.urbanfarming.service;

import com.urbanfarming.alerts.AlertService;
import com.urbanfarming.dao.CropDao;
import com.urbanfarming.dao.SensorReadingDao;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.exceptions.InvalidSensorReadingException;
import com.urbanfarming.model.Crop;
import com.urbanfarming.model.SensorReading;
import com.urbanfarming.utils.ValidationUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Default implementation of {@link MonitoringService} with sensor validation
 * and optional alert evaluation on new readings.
 */
public class MonitoringServiceImpl implements MonitoringService {

    private final SensorReadingDao sensorReadingDao;
    private final CropDao cropDao;
    private AlertService alertService;

    public MonitoringServiceImpl(SensorReadingDao sensorReadingDao, CropDao cropDao) {
        this(sensorReadingDao, cropDao, null);
    }

    public MonitoringServiceImpl(SensorReadingDao sensorReadingDao,
                                 CropDao cropDao,
                                 AlertService alertService) {
        this.sensorReadingDao = sensorReadingDao;
        this.cropDao = cropDao;
        this.alertService = alertService;
    }

    public void setAlertService(AlertService alertService) {
        this.alertService = alertService;
    }

    @Override
    public SensorReading recordReading(SensorReading reading)
            throws InvalidSensorReadingException, DatabaseException {
        ValidationUtils.validateSensorReading(reading);
        Crop crop = cropDao.findById(reading.getCropId())
                .orElseThrow(() -> new InvalidSensorReadingException(
                        "Cannot record reading: no crop found with ID " + reading.getCropId()));
        if (reading.getRecordedAt() == null) {
            reading.setRecordedAt(LocalDateTime.now());
        }

        SensorReading saved = sensorReadingDao.save(reading);
        if (alertService != null) {
            alertService.evaluateReading(crop, saved);
        }
        return saved;
    }

    @Override
    public SensorReading generateSimulatedReading(int cropId)
            throws InvalidSensorReadingException, DatabaseException {
        Crop crop = cropDao.findById(cropId)
                .orElseThrow(() -> new InvalidSensorReadingException(
                        "Cannot simulate reading: no crop found with ID " + cropId));

        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double tempMid = (crop.getOptimalTempMin() + crop.getOptimalTempMax()) / 2.0;
        double humMid = (crop.getOptimalHumidityMin() + crop.getOptimalHumidityMax()) / 2.0;
        double moistMid = (crop.getOptimalMoistureMin() + crop.getOptimalMoistureMax()) / 2.0;

        // Include slight variance so readings occasionally cross optimal bounds
        double temp = roundOne(tempMid + rng.nextDouble(-6.0, 6.0));
        double humidity = clampPercent(roundOne(humMid + rng.nextDouble(-15.0, 15.0)));
        double moisture = clampPercent(roundOne(moistMid + rng.nextDouble(-18.0, 12.0)));
        double light = roundOne(rng.nextDouble(2500.0, 35000.0));

        SensorReading simulated = new SensorReading(cropId, temp, humidity, moisture, light, true, LocalDateTime.now());
        return recordReading(simulated);
    }

    @Override
    public List<SensorReading> getReadingsForCrop(int cropId) throws DatabaseException {
        return sensorReadingDao.findByCropId(cropId);
    }

    @Override
    public List<SensorReading> getAllReadings() throws DatabaseException {
        return sensorReadingDao.findAll();
    }

    @Override
    public Optional<SensorReading> getLatestReadingForCrop(int cropId) throws DatabaseException {
        return sensorReadingDao.findLatestByCropId(cropId);
    }

    @Override
    public Map<Integer, SensorReading> getLatestReadingsByCrop() throws DatabaseException {
        Map<Integer, SensorReading> latestMap = new LinkedHashMap<>();
        for (SensorReading reading : sensorReadingDao.findLatestForAllCrops()) {
            latestMap.put(reading.getCropId(), reading);
        }
        return latestMap;
    }

    private static double clampPercent(double value) {
        return Math.max(0.0, Math.min(100.0, value));
    }

    private static double roundOne(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}

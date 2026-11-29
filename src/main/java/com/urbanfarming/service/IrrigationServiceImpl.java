package com.urbanfarming.service;

import com.urbanfarming.dao.CropDao;
import com.urbanfarming.dao.IrrigationRecordDao;
import com.urbanfarming.dao.SensorReadingDao;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.Crop;
import com.urbanfarming.model.IrrigationRecord;
import com.urbanfarming.model.IrrigationStatus;
import com.urbanfarming.model.SensorReading;
import com.urbanfarming.utils.ValidationUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Default implementation of {@link IrrigationService}.
 */
public class IrrigationServiceImpl implements IrrigationService {

    private final IrrigationRecordDao irrigationRecordDao;
    private final CropDao cropDao;
    private final SensorReadingDao sensorReadingDao;

    public IrrigationServiceImpl(IrrigationRecordDao irrigationRecordDao,
                                 CropDao cropDao,
                                 SensorReadingDao sensorReadingDao) {
        this.irrigationRecordDao = irrigationRecordDao;
        this.cropDao = cropDao;
        this.sensorReadingDao = sensorReadingDao;
    }

    @Override
    public Optional<IrrigationRecord> evaluateIrrigationNeed(int cropId) throws DatabaseException {
        Optional<Crop> cropOpt = cropDao.findById(cropId);
        Optional<SensorReading> latestOpt = sensorReadingDao.findLatestByCropId(cropId);

        if (cropOpt.isEmpty() || latestOpt.isEmpty()) {
            return Optional.empty();
        }

        Crop crop = cropOpt.get();
        SensorReading reading = latestOpt.get();
        double moistureDeficit = crop.getOptimalMoistureMin() - reading.getSoilMoisturePercent();
        if (moistureDeficit <= 0.0) {
            return Optional.empty();
        }

        double baseLiters = Math.max(0.5, moistureDeficit * 0.25);
        if (reading.getTemperatureCelsius() > crop.getOptimalTempMax()) {
            baseLiters *= 1.20;
        }
        double roundedLiters = Math.round(baseLiters * 100.0) / 100.0;

        String notes = String.format(
                "Soil moisture %.1f%% is below optimal minimum %.1f%% (deficit %.1f%%).",
                reading.getSoilMoisturePercent(), crop.getOptimalMoistureMin(), moistureDeficit);

        Optional<IrrigationRecord> existingPending = irrigationRecordDao.findByCropId(cropId).stream()
                .filter(r -> r.getStatus() == IrrigationStatus.RECOMMENDED)
                .findFirst();

        if (existingPending.isPresent()) {
            IrrigationRecord rec = existingPending.get();
            rec.setWaterAmountLiters(roundedLiters);
            rec.setIrrigatedAt(LocalDateTime.now());
            rec.setNotes(notes);
            irrigationRecordDao.update(rec);
            return Optional.of(rec);
        }

        IrrigationRecord recommendation = new IrrigationRecord(
                cropId,
                roundedLiters,
                "Drip Irrigation",
                IrrigationStatus.RECOMMENDED,
                LocalDateTime.now(),
                notes
        );
        return Optional.of(irrigationRecordDao.save(recommendation));
    }

    @Override
    public IrrigationRecord recordIrrigation(IrrigationRecord record) throws DatabaseException {
        ValidationUtils.validateIrrigationRecord(record);
        return irrigationRecordDao.save(record);
    }

    @Override
    public boolean markIrrigationCompleted(int recordId) throws DatabaseException {
        Optional<IrrigationRecord> existingOpt = irrigationRecordDao.findById(recordId);
        if (existingOpt.isEmpty()) {
            return false;
        }
        IrrigationRecord record = existingOpt.get();
        record.setStatus(IrrigationStatus.COMPLETED);
        record.setIrrigatedAt(LocalDateTime.now());
        return irrigationRecordDao.update(record);
    }

    @Override
    public List<IrrigationRecord> getIrrigationHistory(int cropId) throws DatabaseException {
        return irrigationRecordDao.findByCropId(cropId);
    }

    @Override
    public List<IrrigationRecord> getAllIrrigationRecords() throws DatabaseException {
        return irrigationRecordDao.findAll();
    }
}

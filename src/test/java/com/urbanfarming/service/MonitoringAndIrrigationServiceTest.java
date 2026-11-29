package com.urbanfarming.service;

import com.urbanfarming.alerts.AlertServiceImpl;
import com.urbanfarming.dao.AlertDao;
import com.urbanfarming.dao.CropDao;
import com.urbanfarming.dao.IrrigationRecordDao;
import com.urbanfarming.dao.SensorReadingDao;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.exceptions.InvalidSensorReadingException;
import com.urbanfarming.model.Alert;
import com.urbanfarming.model.Crop;
import com.urbanfarming.model.IrrigationRecord;
import com.urbanfarming.model.IrrigationStatus;
import com.urbanfarming.model.SensorReading;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MonitoringAndIrrigationServiceTest {

    @Test
    void recordingDryReadingTriggersAlertAndIrrigationRecommendation()
            throws DatabaseException, InvalidSensorReadingException {
        StubCropDao cropDao = new StubCropDao();
        Crop lettuce = cropDao.save(new Crop("Lettuce", "Butterhead",
                16, 24, 50, 75, 45, 70, LocalDate.now(), "Rack A"));

        StubReadingDao readingDao = new StubReadingDao();
        StubIrrigationDao irrigationDao = new StubIrrigationDao();
        StubAlertDao alertDao = new StubAlertDao();

        AlertServiceImpl alertService = new AlertServiceImpl(alertDao);
        MonitoringService monitoringService = new MonitoringServiceImpl(readingDao, cropDao, alertService);
        IrrigationService irrigationService = new IrrigationServiceImpl(irrigationDao, cropDao, readingDao);

        // Soil moisture 30% < optimal min 45% -> triggers alert + irrigation recommendation
        SensorReading manual = monitoringService.recordReading(new SensorReading(
                lettuce.getId(), 21.0, 60.0, 30.0, 9000.0, LocalDateTime.now()));
        assertFalse(manual.isSimulated());

        assertEquals(1, alertDao.findAll().size());
        Optional<IrrigationRecord> rec = irrigationService.evaluateIrrigationNeed(lettuce.getId());
        assertTrue(rec.isPresent());
        assertEquals(IrrigationStatus.RECOMMENDED, rec.get().getStatus());
        assertTrue(rec.get().getWaterAmountLiters() > 0.0);

        // Re-evaluating pending need updates existing recommendation instead of duplicating
        assertTrue(irrigationService.evaluateIrrigationNeed(lettuce.getId()).isPresent());
        assertEquals(1, irrigationDao.findByCropId(lettuce.getId()).size());

        // Simulated reading is marked simulated=true
        SensorReading sim = monitoringService.generateSimulatedReading(lettuce.getId());
        assertTrue(sim.isSimulated());
    }

    @Test
    void adequateSoilMoistureReturnsNoIrrigationRecommendation()
            throws DatabaseException, InvalidSensorReadingException {
        StubCropDao cropDao = new StubCropDao();
        Crop mint = cropDao.save(new Crop("Mint", "Spearmint",
                15, 26, 50, 80, 40, 75, LocalDate.now(), "Tray 2"));

        StubReadingDao readingDao = new StubReadingDao();
        StubIrrigationDao irrigationDao = new StubIrrigationDao();
        MonitoringService monitoringService = new MonitoringServiceImpl(readingDao, cropDao);
        IrrigationService irrigationService = new IrrigationServiceImpl(irrigationDao, cropDao, readingDao);

        monitoringService.recordReading(new SensorReading(
                mint.getId(), 22.0, 65.0, 55.0, 11000.0, LocalDateTime.now()));

        assertFalse(irrigationService.evaluateIrrigationNeed(mint.getId()).isPresent());
    }

    @Test
    void recordingReadingForUnknownCropThrowsException() {
        MonitoringService monitoringService = new MonitoringServiceImpl(new StubReadingDao(), new StubCropDao());
        SensorReading reading = new SensorReading(999, 22.0, 60.0, 50.0, 10000.0, LocalDateTime.now());
        assertThrows(InvalidSensorReadingException.class, () -> monitoringService.recordReading(reading));
    }

    private static class StubCropDao implements CropDao {
        private final List<Crop> store = new ArrayList<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Crop save(Crop entity) {
            entity.setId(seq.getAndIncrement());
            store.add(entity);
            return entity;
        }

        @Override
        public Optional<Crop> findById(Integer id) {
            return store.stream().filter(c -> c.getId() == id).findFirst();
        }

        @Override
        public Optional<Crop> findByName(String name) {
            return store.stream().filter(c -> c.getName().equalsIgnoreCase(name)).findFirst();
        }

        @Override
        public List<Crop> findAll() {
            return List.copyOf(store);
        }

        @Override
        public boolean update(Crop entity) {
            return findById(entity.getId()).isPresent();
        }

        @Override
        public boolean deleteById(Integer id) {
            return store.removeIf(c -> c.getId() == id);
        }
    }

    private static class StubReadingDao implements SensorReadingDao {
        private final List<SensorReading> store = new ArrayList<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public SensorReading save(SensorReading entity) {
            entity.setId(seq.getAndIncrement());
            store.add(entity);
            return entity;
        }

        @Override
        public Optional<SensorReading> findById(Integer id) {
            return store.stream().filter(r -> r.getId() == id).findFirst();
        }

        @Override
        public List<SensorReading> findAll() {
            return List.copyOf(store);
        }

        @Override
        public List<SensorReading> findByCropId(int cropId) {
            return store.stream().filter(r -> r.getCropId() == cropId).toList();
        }

        @Override
        public Optional<SensorReading> findLatestByCropId(int cropId) {
            List<SensorReading> matches = findByCropId(cropId);
            return matches.isEmpty() ? Optional.empty() : Optional.of(matches.get(matches.size() - 1));
        }

        @Override
        public List<SensorReading> findLatestForAllCrops() {
            return List.copyOf(store);
        }

        @Override
        public boolean update(SensorReading entity) {
            return false;
        }

        @Override
        public boolean deleteById(Integer id) {
            return store.removeIf(r -> r.getId() == id);
        }
    }

    private static class StubIrrigationDao implements IrrigationRecordDao {
        private final List<IrrigationRecord> store = new ArrayList<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public IrrigationRecord save(IrrigationRecord entity) {
            entity.setId(seq.getAndIncrement());
            store.add(entity);
            return entity;
        }

        @Override
        public Optional<IrrigationRecord> findById(Integer id) {
            return store.stream().filter(r -> r.getId() == id).findFirst();
        }

        @Override
        public List<IrrigationRecord> findAll() {
            return List.copyOf(store);
        }

        @Override
        public List<IrrigationRecord> findByCropId(int cropId) {
            return store.stream().filter(r -> r.getCropId() == cropId).toList();
        }

        @Override
        public boolean update(IrrigationRecord entity) {
            return findById(entity.getId()).isPresent();
        }

        @Override
        public boolean deleteById(Integer id) {
            return store.removeIf(r -> r.getId() == id);
        }
    }

    private static class StubAlertDao implements AlertDao {
        private final List<Alert> store = new ArrayList<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public Alert save(Alert entity) {
            entity.setId(seq.getAndIncrement());
            store.add(entity);
            return entity;
        }

        @Override
        public Optional<Alert> findById(Integer id) {
            return store.stream().filter(a -> a.getId() == id).findFirst();
        }

        @Override
        public List<Alert> findAll() {
            return List.copyOf(store);
        }

        @Override
        public List<Alert> findByCropId(int cropId) {
            return store.stream().filter(a -> a.getCropId() == cropId).toList();
        }

        @Override
        public List<Alert> findUnacknowledged() {
            return store.stream().filter(a -> !a.isAcknowledged()).toList();
        }

        @Override
        public boolean markAcknowledged(int alertId) {
            return findById(alertId).map(a -> {
                a.setAcknowledged(true);
                return true;
            }).orElse(false);
        }

        @Override
        public boolean update(Alert entity) {
            return false;
        }

        @Override
        public boolean deleteById(Integer id) {
            return store.removeIf(a -> a.getId() == id);
        }
    }
}

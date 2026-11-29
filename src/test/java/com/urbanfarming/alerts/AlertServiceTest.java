package com.urbanfarming.alerts;

import com.urbanfarming.dao.AlertDao;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.model.Alert;
import com.urbanfarming.model.AlertSeverity;
import com.urbanfarming.model.AlertType;
import com.urbanfarming.model.Crop;
import com.urbanfarming.model.SensorReading;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlertServiceTest {

    @Test
    void evaluateReadingAssignsSeverityNotifiesListenersAndTracksCounts() throws DatabaseException {
        InMemoryAlertDao alertDao = new InMemoryAlertDao();
        AlertService alertService = new AlertServiceImpl(alertDao);

        List<Alert> received = new ArrayList<>();
        alertService.addListener(received::add);

        Crop tomato = new Crop(1, LocalDateTime.now(), "Tomato", "Roma",
                18.0, 28.0, 50.0, 75.0, 45.0, 70.0, LocalDate.now(), "");

        // Temp 35.0 (+7.0 above max -> CRITICAL), Humidity 45.0 (-5.0 below min -> WARNING)
        SensorReading extreme = new SensorReading(1, 35.0, 45.0, 55.0, 18000.0, LocalDateTime.now());
        List<Alert> alerts = alertService.evaluateReading(tomato, extreme);

        assertEquals(2, alerts.size());
        assertEquals(2, received.size());
        assertEquals(AlertType.TEMPERATURE_HIGH, alerts.get(0).getAlertType());
        assertEquals(AlertSeverity.CRITICAL, alerts.get(0).getSeverity());
        assertEquals(AlertType.HUMIDITY_LOW, alerts.get(1).getAlertType());
        assertEquals(AlertSeverity.WARNING, alerts.get(1).getSeverity());

        Map<AlertSeverity, Long> counts = alertService.getUnacknowledgedCountBySeverity();
        assertEquals(1L, counts.get(AlertSeverity.CRITICAL));
        assertEquals(1L, counts.get(AlertSeverity.WARNING));

        assertTrue(alertService.acknowledgeAlert(alerts.get(0).getId()));
        assertEquals(1, alertService.getUnacknowledgedAlerts().size());
    }

    @Test
    void duplicateActiveAlertsArePreventedUntilAcknowledged() throws DatabaseException {
        InMemoryAlertDao alertDao = new InMemoryAlertDao();
        AlertService alertService = new AlertServiceImpl(alertDao);

        Crop basil = new Crop(2, LocalDateTime.now(), "Basil", "Genovese",
                18.0, 28.0, 50.0, 75.0, 40.0, 70.0, LocalDate.now(), "");
        SensorReading hot = new SensorReading(2, 33.0, 60.0, 55.0, 15000.0, LocalDateTime.now());

        assertEquals(1, alertService.evaluateReading(basil, hot).size());
        // Repeating the same threshold violation while unacknowledged should not duplicate
        assertEquals(0, alertService.evaluateReading(basil, hot).size());
        assertEquals(1, alertService.getAllAlerts().size());

        // Once acknowledged, a subsequent violation raises a fresh alert
        assertTrue(alertService.acknowledgeAlert(alertService.getAllAlerts().get(0).getId()));
        assertEquals(1, alertService.evaluateReading(basil, hot).size());
        assertEquals(2, alertService.getAllAlerts().size());
    }

    private static class InMemoryAlertDao implements AlertDao {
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
